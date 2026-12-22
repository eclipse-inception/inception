/*
 * Licensed to the Technische Universität Darmstadt under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The Technische Universität Darmstadt
 * licenses this file to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 * with the License.
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.tudarmstadt.ukp.inception;

import static de.tudarmstadt.ukp.inception.support.deployment.DeploymentModeService.PROFILE_APPLICATION_MODE;
import static de.tudarmstadt.ukp.inception.support.deployment.DeploymentModeService.PROFILE_AUTH_MODE_DATABASE;
import static de.tudarmstadt.ukp.inception.support.deployment.DeploymentModeService.PROFILE_INTERNAL_SERVER;
import static de.tudarmstadt.ukp.inception.support.deployment.DeploymentModeService.PROFILE_PRODUCTION_MODE;
import static java.lang.System.getProperty;
import static java.net.URLEncoder.encode;
import static java.net.http.HttpClient.Redirect.NEVER;
import static java.net.http.HttpClient.Redirect.NORMAL;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.time.temporal.ChronoUnit.SECONDS;
import static javax.xml.crypto.dsig.CanonicalizationMethod.EXCLUSIVE;
import static javax.xml.crypto.dsig.DigestMethod.SHA256;
import static javax.xml.crypto.dsig.SignatureMethod.RSA_SHA256;
import static javax.xml.crypto.dsig.Transform.ENVELOPED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.boot.test.context.SpringBootTest.WebEnvironment.RANDOM_PORT;

import java.io.ByteArrayInputStream;
import java.io.StringReader;
import java.io.StringWriter;
import java.net.CookieHandler;
import java.net.CookieManager;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.Certificate;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.zip.Inflater;
import java.util.zip.InflaterInputStream;

import javax.xml.crypto.dsig.XMLSignatureFactory;
import javax.xml.crypto.dsig.dom.DOMSignContext;
import javax.xml.crypto.dsig.spec.C14NMethodParameterSpec;
import javax.xml.crypto.dsig.spec.TransformParameterSpec;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;

import de.tudarmstadt.ukp.clarin.webanno.security.Realm;
import de.tudarmstadt.ukp.clarin.webanno.security.UserDao;
import de.tudarmstadt.ukp.inception.app.config.InceptionApplicationContextInitializer;

/**
 * Runs a SAML login against the full application, configured through the same settings as described
 * in the administrator guide. The test itself plays the role of the identity provider.
 */
@ActiveProfiles({ //
        PROFILE_APPLICATION_MODE, //
        PROFILE_AUTH_MODE_DATABASE, //
        PROFILE_INTERNAL_SERVER, //
        PROFILE_PRODUCTION_MODE })
@SpringBootTest( //
        classes = INCEpTION.class, //
        webEnvironment = RANDOM_PORT, //
        properties = { //
                "running.from.commandline=true", //
                "spring.main.banner-mode=off", //
                "database.url=jdbc:hsqldb:mem:samltestdb;hsqldb.tx=mvcc", //
                "spring.jpa.hibernate.ddl-auto=create-drop", //
                // Without any user, the login page only offers to create the administrator account
                "security.default-admin-username=admin", //
                "security.default-admin-password={noop}not-used" })
@ContextConfiguration(initializers = InceptionApplicationContextInitializer.class)
@DirtiesContext // Stops the application before its temporary home folder is deleted
public class InceptionSamlLoginIntegrationTest
{
    private static final String REGISTRATION_ID = "inception-client-saml";
    private static final String IDP_ENTITY_ID = "https://idp.example.org/realms/test";
    private static final String IDP_SSO_URL = "https://idp.example.org/realms/test/protocol/saml";
    private static final String USER_NAME = "anno1";

    private static final String KEY_ALIAS = "idp";
    private static final String KEY_STORE_PASSWORD = "changeit";

    private static @TempDir Path appHome;
    private static @TempDir Path idpHome;
    private static Path idpCertificateFile;
    private static PrivateKey idpKey;
    private static Certificate idpCertificate;

    private @Value("${local.server.port}") int port;
    private @Autowired UserDao userService;

    @BeforeAll
    static void setupClass() throws Exception
    {
        idpCertificateFile = createIdentityProviderKey();
    }

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry aRegistry)
    {
        aRegistry.add("inception.home", () -> appHome.toString());

        var idp = "spring.security.saml2.relyingparty.registration." + REGISTRATION_ID
                + ".assertingparty.";
        aRegistry.add(idp + "entity-id", () -> IDP_ENTITY_ID);
        aRegistry.add(idp + "verification.credentials[0].certificate-location",
                () -> idpCertificateFile.toUri().toString());
        aRegistry.add(idp + "singlesignon.url", () -> IDP_SSO_URL);
        aRegistry.add(idp + "singlesignon.sign-request", () -> "false");
    }

    @Test
    void userCanLogInThroughIdentityProvider() throws Exception
    {
        var client = createClient(NEVER);

        // The login page offers the identity provider
        var loginPage = get(client, "/login.html");
        assertThat(loginPage.body()) //
                .contains("href=\"/saml2/authenticate/" + REGISTRATION_ID + "\"");

        // Selecting it sends the user to the identity provider with a login request
        var toIdp = get(client, "/saml2/authenticate/" + REGISTRATION_ID);
        assertThat(toIdp.statusCode()).isEqualTo(302);
        var idpUrl = toIdp.headers().firstValue("Location").orElseThrow();
        assertThat(idpUrl).startsWith(IDP_SSO_URL + "?");
        var requestId = extractLoginRequest(idpUrl).getDocumentElement().getAttribute("ID");

        // The identity provider learns from the metadata where to send the user back to
        var metadata = parse(
                get(client, "/saml2/service-provider-metadata/" + REGISTRATION_ID).body());
        var spEntityId = metadata.getDocumentElement().getAttribute("entityID");
        var consumerUrl = ((Element) metadata
                .getElementsByTagNameNS("*", "AssertionConsumerService").item(0))
                        .getAttribute("Location");

        // The user returns with a signed response and is logged in
        var response = createSignedResponse(requestId, spEntityId, consumerUrl);
        var encodedResponse = Base64.getEncoder().encodeToString(response.getBytes(UTF_8));
        var afterLogin = client.send(HttpRequest.newBuilder(URI.create(consumerUrl)) //
                .header("Content-Type", "application/x-www-form-urlencoded") //
                .POST(BodyPublishers.ofString("SAMLResponse=" + encode(encodedResponse, UTF_8))) //
                .build(), BodyHandlers.ofString());
        assertThat(afterLogin.statusCode()).isEqualTo(302);
        assertThat(afterLogin.headers().firstValue("Location").orElseThrow()) //
                .doesNotContain("login.html");

        assertThat(userService.get(USER_NAME).getRealm())
                .isEqualTo(Realm.REALM_EXTERNAL_PREFIX + REGISTRATION_ID);

        // The start page is now accessible in this session, but not without having logged in
        var loggedInClient = createClient(NORMAL, client.cookieHandler().orElseThrow());
        var startPage = get(loggedInClient, "/");
        assertThat(startPage.statusCode()).isEqualTo(200);
        assertThat(startPage.uri().getPath()).isEqualTo("/");
        assertThat(get(createClient(NORMAL), "/").uri().getPath()).isEqualTo("/login.html");
    }

    private static HttpClient createClient(Redirect aRedirect)
    {
        return createClient(aRedirect, new CookieManager());
    }

    private static HttpClient createClient(Redirect aRedirect, CookieHandler aCookies)
    {
        return HttpClient.newBuilder() //
                .connectTimeout(Duration.ofSeconds(60)) //
                .cookieHandler(aCookies) //
                .followRedirects(aRedirect) //
                .build();
    }

    private HttpResponse<String> get(HttpClient aClient, String aPath) throws Exception
    {
        return aClient.send(
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + aPath)).build(),
                BodyHandlers.ofString());
    }

    private static Document extractLoginRequest(String aIdpUrl) throws Exception
    {
        var parameter = List.of(URI.create(aIdpUrl).getRawQuery().split("&")).stream() //
                .filter(p -> p.startsWith("SAMLRequest=")) //
                .findFirst().orElseThrow() //
                .substring("SAMLRequest=".length());
        var deflated = Base64.getMimeDecoder().decode(URLDecoder.decode(parameter, UTF_8));
        try (var is = new InflaterInputStream(new ByteArrayInputStream(deflated),
                new Inflater(true))) {
            return parse(new String(is.readAllBytes(), UTF_8));
        }
    }

    private static String createSignedResponse(String aRequestId, String aSpEntityId,
            String aConsumerUrl)
        throws Exception
    {
        var now = Instant.now().truncatedTo(SECONDS);
        var expiry = now.plusSeconds(300);

        var doc = parse(
                """
                        <samlp:Response xmlns:samlp="urn:oasis:names:tc:SAML:2.0:protocol"
                            xmlns:saml="urn:oasis:names:tc:SAML:2.0:assertion" ID="response-1"
                            Version="2.0" IssueInstant="%1$s" Destination="%3$s" InResponseTo="%4$s">
                          <saml:Issuer>%5$s</saml:Issuer>
                          <samlp:Status>
                            <samlp:StatusCode Value="urn:oasis:names:tc:SAML:2.0:status:Success"/>
                          </samlp:Status>
                          <saml:Assertion ID="assertion-1" Version="2.0" IssueInstant="%1$s">
                            <saml:Issuer>%5$s</saml:Issuer>
                            <saml:Subject>
                              <saml:NameID>%7$s</saml:NameID>
                              <saml:SubjectConfirmation Method="urn:oasis:names:tc:SAML:2.0:cm:bearer">
                                <saml:SubjectConfirmationData InResponseTo="%4$s" Recipient="%3$s"
                                    NotOnOrAfter="%2$s"/>
                              </saml:SubjectConfirmation>
                            </saml:Subject>
                            <saml:Conditions NotBefore="%1$s" NotOnOrAfter="%2$s">
                              <saml:AudienceRestriction>
                                <saml:Audience>%6$s</saml:Audience>
                              </saml:AudienceRestriction>
                            </saml:Conditions>
                            <saml:AuthnStatement AuthnInstant="%1$s">
                              <saml:AuthnContext>
                                <saml:AuthnContextClassRef>urn:oasis:names:tc:SAML:2.0:ac:classes:unspecified</saml:AuthnContextClassRef>
                              </saml:AuthnContext>
                            </saml:AuthnStatement>
                          </saml:Assertion>
                        </samlp:Response>
                        """
                        .formatted(now, expiry, aConsumerUrl, aRequestId, IDP_ENTITY_ID,
                                aSpEntityId, USER_NAME));

        var response = doc.getDocumentElement();
        response.setIdAttribute("ID", true);

        var factory = XMLSignatureFactory.getInstance("DOM");
        var noParams = (C14NMethodParameterSpec) null;
        var reference = factory.newReference("#" + response.getAttribute("ID"),
                factory.newDigestMethod(SHA256, null),
                List.of(factory.newTransform(ENVELOPED, (TransformParameterSpec) null),
                        factory.newTransform(EXCLUSIVE, noParams)),
                null, null);
        var signedInfo = factory.newSignedInfo(
                factory.newCanonicalizationMethod(EXCLUSIVE, noParams),
                factory.newSignatureMethod(RSA_SHA256, null), List.of(reference));

        // The SAML schema wants the signature between the issuer and the status
        var status = response.getElementsByTagNameNS("*", "Status").item(0);
        var signContext = new DOMSignContext(idpKey, response, status);
        signContext.setDefaultNamespacePrefix("ds");
        var keyInfoFactory = factory.getKeyInfoFactory();
        var keyInfo = keyInfoFactory
                .newKeyInfo(List.of(keyInfoFactory.newX509Data(List.of(idpCertificate))));
        factory.newXMLSignature(signedInfo, keyInfo).sign(signContext);

        // Identity providers like Keycloak send the certificate as a single line. Decoding it that
        // way is what fails with commons-codec 1.23.0 (CODEC-348).
        var certificate = response.getElementsByTagNameNS("*", "X509Certificate").item(0);
        certificate.setTextContent(certificate.getTextContent().replaceAll("\\s", ""));

        var writer = new StringWriter();
        TransformerFactory.newInstance().newTransformer().transform(new DOMSource(doc),
                new StreamResult(writer));
        return writer.toString();
    }

    private static Document parse(String aXml) throws Exception
    {
        var factory = DocumentBuilderFactory.newInstance();
        factory.setNamespaceAware(true);
        return factory.newDocumentBuilder().parse(new InputSource(new StringReader(aXml)));
    }

    /**
     * Creates the key of the identity provider with the JDK's keytool, so that there is no need to
     * keep a private key in the repository.
     */
    private static Path createIdentityProviderKey() throws Exception
    {
        var keyStoreFile = idpHome.resolve("idp.p12");
        var process = new ProcessBuilder(
                Path.of(getProperty("java.home"), "bin", "keytool").toString(), "-genkeypair",
                "-alias", KEY_ALIAS, "-keyalg", "RSA", "-keysize", "2048", "-dname",
                "CN=idp.example.org", "-storetype", "PKCS12", "-keystore", keyStoreFile.toString(),
                "-storepass", KEY_STORE_PASSWORD) //
                        .redirectErrorStream(true) //
                        .start();
        var output = new String(process.getInputStream().readAllBytes(), UTF_8);
        assertThat(process.waitFor()).as(output).isZero();

        var password = KEY_STORE_PASSWORD.toCharArray();
        var keyStore = KeyStore.getInstance(keyStoreFile.toFile(), password);
        idpKey = (PrivateKey) keyStore.getKey(KEY_ALIAS, password);
        idpCertificate = keyStore.getCertificate(KEY_ALIAS);

        var certificate = Base64.getMimeEncoder().encodeToString(idpCertificate.getEncoded());
        return Files.writeString(idpHome.resolve("idp.crt"),
                "-----BEGIN CERTIFICATE-----\n" + certificate + "\n-----END CERTIFICATE-----\n");
    }
}
