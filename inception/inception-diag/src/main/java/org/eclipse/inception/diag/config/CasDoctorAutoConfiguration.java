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
package org.eclipse.inception.diag.config;

import java.util.List;

import org.eclipse.inception.diag.CasDoctor;
import org.eclipse.inception.diag.CasDoctorImpl;
import org.eclipse.inception.diag.ChecksRegistry;
import org.eclipse.inception.diag.ChecksRegistryImpl;
import org.eclipse.inception.diag.RepairsRegistry;
import org.eclipse.inception.diag.RepairsRegistryImpl;
import org.eclipse.inception.diag.checks.AllAnnotationsStartAndEndWithCharactersCheck;
import org.eclipse.inception.diag.checks.AllAnnotationsStartAndEndWithinSentencesCheck;
import org.eclipse.inception.diag.checks.AllAnnotationsWithinDocumentTextCheck;
import org.eclipse.inception.diag.checks.AllFeatureStructuresIndexedCheck;
import org.eclipse.inception.diag.checks.CASMetadataTypeIsPresentCheck;
import org.eclipse.inception.diag.checks.Check;
import org.eclipse.inception.diag.checks.DanglingRelationsCheck;
import org.eclipse.inception.diag.checks.DocumentTextStartsWithBomCheck;
import org.eclipse.inception.diag.checks.FeatureAttachedSpanAnnotationsTrulyAttachedCheck;
import org.eclipse.inception.diag.checks.LinksReachableThroughChainsCheck;
import org.eclipse.inception.diag.checks.NegativeSizeAnnotationsCheck;
import org.eclipse.inception.diag.checks.NoMultipleIncomingRelationsCheck;
import org.eclipse.inception.diag.checks.NoZeroSizeTokensAndSentencesCheck;
import org.eclipse.inception.diag.checks.PdfStructurePresentInNonInitialCasCheck;
import org.eclipse.inception.diag.checks.RelationOffsetsCheck;
import org.eclipse.inception.diag.checks.TokensAndSententencedDoNotOverlapCheck;
import org.eclipse.inception.diag.checks.UniqueDocumentAnnotationCheck;
import org.eclipse.inception.diag.checks.UnreachableAnnotationsCheck;
import org.eclipse.inception.diag.checks.XmlStructurePresentInNonInitialCasCheck;
import org.eclipse.inception.diag.repairs.ClampAnnotationsToDocumentTextRepair;
import org.eclipse.inception.diag.repairs.CoverAllTextInSentencesRepair;
import org.eclipse.inception.diag.repairs.ReattachFeatureAttachedSpanAnnotationsAndDeleteExtrasRepair;
import org.eclipse.inception.diag.repairs.ReattachFeatureAttachedSpanAnnotationsRepair;
import org.eclipse.inception.diag.repairs.ReindexFeatureAttachedSpanAnnotationsRepair;
import org.eclipse.inception.diag.repairs.RelationOffsetsRepair;
import org.eclipse.inception.diag.repairs.RemoveBomRepair;
import org.eclipse.inception.diag.repairs.RemoveDanglingChainLinksRepair;
import org.eclipse.inception.diag.repairs.RemoveDanglingFeatureAttachedSpanAnnotationsRepair;
import org.eclipse.inception.diag.repairs.RemoveDanglingRelationsRepair;
import org.eclipse.inception.diag.repairs.RemovePdfStructureFromNonInitialCasRepair;
import org.eclipse.inception.diag.repairs.RemoveXmlStructureFromNonInitialCasRepair;
import org.eclipse.inception.diag.repairs.RemoveZeroSizeTokensAndSentencesRepair;
import org.eclipse.inception.diag.repairs.Repair;
import org.eclipse.inception.diag.repairs.SwitchBeginAndEndOnNegativeSizedAnnotationsRepair;
import org.eclipse.inception.diag.repairs.TrimAnnotationsRepair;
import org.eclipse.inception.diag.repairs.UpgradeCasRepair;
import org.eclipse.inception.schema.api.AnnotationSchemaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

@Configuration
@EnableConfigurationProperties(CasDoctorPropertiesImpl.class)
public class CasDoctorAutoConfiguration
{
    @Bean
    CasDoctor casDoctor(CasDoctorProperties aProperties, ChecksRegistry aChecksRegistry,
            RepairsRegistry aRepairsRegistry)
    {
        return new CasDoctorImpl(aProperties, aChecksRegistry, aRepairsRegistry);
    }

    @Bean
    public ChecksRegistry checksRegistry(@Lazy @Autowired(required = false) List<Check> aExtensions)
    {
        return new ChecksRegistryImpl(aExtensions);
    }

    @Bean
    public RepairsRegistry repairsRegistry(
            @Lazy @Autowired(required = false) List<Repair> aExtensions)
    {
        return new RepairsRegistryImpl(aExtensions);
    }

    @Bean
    public AllFeatureStructuresIndexedCheck allFeatureStructuresIndexedCheck()
    {
        return new AllFeatureStructuresIndexedCheck();
    }

    @Bean
    public CASMetadataTypeIsPresentCheck casMetadataTypeIsPresentCheck()
    {
        return new CASMetadataTypeIsPresentCheck();
    }

    @Bean
    public DanglingRelationsCheck danglingRelationsCheck(AnnotationSchemaService aAnnotationService)
    {
        return new DanglingRelationsCheck(aAnnotationService);
    }

    @Bean
    public FeatureAttachedSpanAnnotationsTrulyAttachedCheck featureAttachedSpanAnnotationsTrulyAttachedCheck(
            AnnotationSchemaService aAnnotationService)
    {
        return new FeatureAttachedSpanAnnotationsTrulyAttachedCheck(aAnnotationService);
    }

    @Bean
    public LinksReachableThroughChainsCheck linksReachableThroughChainsCheck(
            AnnotationSchemaService aAnnotationService)
    {
        return new LinksReachableThroughChainsCheck(aAnnotationService);
    }

    @Bean
    public NoMultipleIncomingRelationsCheck noMultipleIncomingRelationsCheck(
            AnnotationSchemaService aAnnotationService)
    {
        return new NoMultipleIncomingRelationsCheck(aAnnotationService);
    }

    @Bean
    public NoZeroSizeTokensAndSentencesCheck noZeroSizeTokensAndSentencesCheck()
    {
        return new NoZeroSizeTokensAndSentencesCheck();
    }

    @Bean
    public RelationOffsetsCheck relationOffsetsCheck(AnnotationSchemaService aAnnotationService)
    {
        return new RelationOffsetsCheck(aAnnotationService);
    }

    @Bean
    public UniqueDocumentAnnotationCheck uniqueDocumentAnnotationCheck()
    {
        return new UniqueDocumentAnnotationCheck();
    }

    @Bean
    public ReattachFeatureAttachedSpanAnnotationsAndDeleteExtrasRepair //
            reattachFeatureAttachedSpanAnnotationsAndDeleteExtrasRepair(
                    AnnotationSchemaService aAnnotationService)
    {
        return new ReattachFeatureAttachedSpanAnnotationsAndDeleteExtrasRepair(aAnnotationService);
    }

    @Bean
    public ReattachFeatureAttachedSpanAnnotationsRepair reattachFeatureAttachedSpanAnnotationsRepair(
            AnnotationSchemaService aAnnotationService)
    {
        return new ReattachFeatureAttachedSpanAnnotationsRepair(aAnnotationService);
    }

    @Bean
    public ReindexFeatureAttachedSpanAnnotationsRepair reindexFeatureAttachedSpanAnnotationsRepair(
            AnnotationSchemaService aAnnotationService)
    {
        return new ReindexFeatureAttachedSpanAnnotationsRepair(aAnnotationService);
    }

    @Bean
    public RelationOffsetsRepair relationOffsetsRepair(AnnotationSchemaService aAnnotationService)
    {
        return new RelationOffsetsRepair(aAnnotationService);
    }

    @Bean
    public RemoveDanglingChainLinksRepair removeDanglingChainLinksRepair(
            AnnotationSchemaService aAnnotationService)
    {
        return new RemoveDanglingChainLinksRepair(aAnnotationService);
    }

    @Bean
    public RemoveDanglingFeatureAttachedSpanAnnotationsRepair removeDanglingFeatureAttachedSpanAnnotationsRepair(
            AnnotationSchemaService aAnnotationService)
    {
        return new RemoveDanglingFeatureAttachedSpanAnnotationsRepair(aAnnotationService);
    }

    @Bean
    public RemoveDanglingRelationsRepair removeDanglingRelationsRepair(
            AnnotationSchemaService aAnnotationService)
    {
        return new RemoveDanglingRelationsRepair(aAnnotationService);
    }

    @Bean
    public RemoveZeroSizeTokensAndSentencesRepair removeZeroSizeTokensAndSentencesRepair()
    {
        return new RemoveZeroSizeTokensAndSentencesRepair();
    }

    @Bean
    public UpgradeCasRepair upgradeCasRepair(AnnotationSchemaService aAnnotationService)
    {
        return new UpgradeCasRepair(aAnnotationService);
    }

    @Bean
    public SwitchBeginAndEndOnNegativeSizedAnnotationsRepair switchBeginAndEndOnNegativeSizedAnnotationsRepair()
    {
        return new SwitchBeginAndEndOnNegativeSizedAnnotationsRepair();
    }

    @Bean
    public NegativeSizeAnnotationsCheck noNegativeSizeAnnotationsCheck()
    {
        return new NegativeSizeAnnotationsCheck();
    }

    @Bean
    public AllAnnotationsWithinDocumentTextCheck allAnnotationsWithinDocumentTextCheck()
    {
        return new AllAnnotationsWithinDocumentTextCheck();
    }

    @Bean
    public ClampAnnotationsToDocumentTextRepair clampAnnotationsToDocumentTextRepair()
    {
        return new ClampAnnotationsToDocumentTextRepair();
    }

    @Bean
    public AllAnnotationsStartAndEndWithinSentencesCheck allAnnotationsStartAndEndWithinSentencesCheck(
            AnnotationSchemaService aAnnotationService)
    {
        return new AllAnnotationsStartAndEndWithinSentencesCheck(aAnnotationService);
    }

    @Bean
    public CoverAllTextInSentencesRepair coverAllTextInSentencesRepair()
    {
        return new CoverAllTextInSentencesRepair();
    }

    @Bean
    public TokensAndSententencedDoNotOverlapCheck tokensAndSententencedDoNotOverlapCheck()
    {
        return new TokensAndSententencedDoNotOverlapCheck();
    }

    @Bean
    public UnreachableAnnotationsCheck unreachableAnnotationsCheck()
    {
        return new UnreachableAnnotationsCheck();
    }

    @Bean
    public AllAnnotationsStartAndEndWithCharactersCheck allAnnotationsStartAndEndWithCharactersCheck(
            AnnotationSchemaService aAnnotationService)
    {
        return new AllAnnotationsStartAndEndWithCharactersCheck(aAnnotationService);
    }

    @Bean
    public TrimAnnotationsRepair trimAnnotationsRepair(AnnotationSchemaService aAnnotationService)
    {
        return new TrimAnnotationsRepair(aAnnotationService);
    }

    @Bean
    public DocumentTextStartsWithBomCheck documentTextStartsWithBomCheck()
    {
        return new DocumentTextStartsWithBomCheck();
    }

    @Bean
    public RemoveBomRepair removeBomRepair()
    {
        return new RemoveBomRepair();
    }

    @Bean
    public XmlStructurePresentInNonInitialCasCheck xmlStructurePresentInNonInitialCasCheck()
    {
        return new XmlStructurePresentInNonInitialCasCheck();
    }

    @Bean
    public RemoveXmlStructureFromNonInitialCasRepair removeXmlStructureFromNonInitialCasRepair()
    {
        return new RemoveXmlStructureFromNonInitialCasRepair();
    }

    @Bean
    public PdfStructurePresentInNonInitialCasCheck pdfStructurePresentInNonInitialCasCheck()
    {
        return new PdfStructurePresentInNonInitialCasCheck();
    }

    @Bean
    public RemovePdfStructureFromNonInitialCasRepair removePdfStructureFromNonInitialCasRepair()
    {
        return new RemovePdfStructureFromNonInitialCasRepair();
    }
}
