/*
 * Copyright (c) Contributors to the Eclipse Foundation
 *
 * See the NOTICE file(s) distributed with this work for additional
 * information regarding copyright ownership.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * SPDX-License-Identifier: Apache-2.0
 */
package org.eclipse.inception.preferences;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import org.eclipse.inception.documents.api.RepositoryAutoConfiguration;
import org.eclipse.inception.model.Project;
import org.eclipse.inception.preferences.PreferenceKey;
import org.eclipse.inception.preferences.PreferencesServiceImpl;
import org.eclipse.inception.project.api.ProjectService;
import org.eclipse.inception.project.config.ProjectServiceAutoConfiguration;
import org.eclipse.inception.security.UserDao;
import org.eclipse.inception.security.config.SecurityAutoConfiguration;
import org.eclipse.inception.security.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@DataJpaTest( //
        showSql = false, //
        properties = { //
                "spring.main.banner-mode=off" })
@EnableAutoConfiguration
@EntityScan({ //
        "org.eclipse.inception.model", //
        "org.eclipse.inception.security.model", //
        "org.eclipse.inception.preferences.model" })
@Import({ //
        SecurityAutoConfiguration.class, //
        ProjectServiceAutoConfiguration.class, //
        RepositoryAutoConfiguration.class })
public class PreferencesServiceImplIntegrationTest
{
    static @TempDir Path tempFolder;

    @DynamicPropertySource
    static void registerDynamicProperties(DynamicPropertyRegistry registry)
    {
        registry.add("repository.path", () -> tempFolder.toAbsolutePath().toString());
    }

    private static final PreferenceKey<TestTraits> KEY = new PreferenceKey<>(TestTraits.class,
            "test.traits");

    private PreferencesServiceImpl sut;

    private @Autowired TestEntityManager testEntityManager;
    private @Autowired ProjectService projectService;
    private @Autowired UserDao userDao;

    @BeforeEach
    public void setUp()
    {
        sut = new PreferencesServiceImpl(testEntityManager.getEntityManager());
    }

    @AfterEach
    public void tearDown()
    {
        testEntityManager.clear();
    }

    @Test
    public void testThatApplicationContextStarts()
    {
    }

    @Test
    public void testThatTraitsForUserCanBeStoredAndLoaded()
    {
        User user = createUser();
        TestTraits expectedTraits = buildTestTraits();
        sut.saveTraitsForUser(KEY, user, expectedTraits);

        TestTraits actualTraits = sut.loadTraitsForUser(KEY, user);

        assertThat(actualTraits).usingRecursiveComparison().isEqualTo(expectedTraits);
    }

    @Test
    public void testThatTraitsForUserHaveDefaultIfNotFound()
    {
        User user = createUser();
        TestTraits expectedTraits = new TestTraits();

        TestTraits actualTraits = sut.loadTraitsForUser(KEY, user);

        assertThat(actualTraits).usingRecursiveComparison().isEqualTo(expectedTraits);
    }

    @Test
    public void testThatTraitsForUserCanBeUpserted()
    {
        User user = createUser();
        TestTraits expectedTraits = buildTestTraits();
        sut.saveTraitsForUser(KEY, user, expectedTraits);
        expectedTraits.setTestString("anotherTestValue");

        sut.saveTraitsForUser(KEY, user, expectedTraits);
        TestTraits actualTraits = sut.loadTraitsForUser(KEY, user);

        assertThat(actualTraits).usingRecursiveComparison().isEqualTo(expectedTraits);
    }

    @Test
    public void testThatTraitsForUserAndProjectCanBeStoredAndLoaded() throws Exception
    {
        User user = createUser();
        Project project = createProject();
        TestTraits expectedTraits = buildTestTraits();

        sut.saveTraitsForUserAndProject(KEY, user, project, expectedTraits);

        TestTraits actualTraits = sut.loadTraitsForUserAndProject(KEY, user, project);

        assertThat(actualTraits).usingRecursiveComparison().isEqualTo(expectedTraits);
    }

    @Test
    public void testThatTraitsForUserAndProjectHaveDefaultIfNotFound() throws IOException
    {
        User user = createUser();
        Project project = createProject();
        TestTraits expectedTraits = new TestTraits();

        TestTraits actualTraits = sut.loadTraitsForUserAndProject(KEY, user, project);

        assertThat(actualTraits).usingRecursiveComparison().isEqualTo(expectedTraits);
    }

    @Test
    public void testThatTraitsForUserAndProjectCanBeUpserted() throws IOException
    {
        User user = createUser();
        Project project = createProject();
        TestTraits expectedTraits = buildTestTraits();
        sut.saveTraitsForUserAndProject(KEY, user, project, expectedTraits);
        expectedTraits.setTestString("anotherTestValue");

        sut.saveTraitsForUserAndProject(KEY, user, project, expectedTraits);
        TestTraits actualTraits = sut.loadTraitsForUserAndProject(KEY, user, project);

        assertThat(actualTraits).usingRecursiveComparison().isEqualTo(expectedTraits);
    }

    private TestTraits buildTestTraits()
    {
        TestTraits traits = new TestTraits();
        traits.setTestBoolean(true);
        traits.setTestString("I am a test string");
        traits.setTestList(List.of("Foo", "Bar", "Baz"));

        return traits;
    }

    private User createUser()
    {
        User user = new User();
        user.setUsername("testUser");
        userDao.create(user);

        return user;
    }

    private Project createProject() throws IOException
    {
        Project project = new Project();
        project.setName("testProject");
        projectService.createProject(project);
        projectService.initializeProject(project);
        return project;
    }

    @SpringBootConfiguration
    public static class TestContext
    {
        // Everything is handled by auto-config
    }
}
