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
package de.tudarmstadt.ukp.inception.curation.merge;

import static de.tudarmstadt.ukp.clarin.webanno.model.AnchoringMode.TOKENS;
import static de.tudarmstadt.ukp.clarin.webanno.model.OverlapMode.ANY_OVERLAP;
import static de.tudarmstadt.ukp.clarin.webanno.model.OverlapMode.NO_OVERLAP;
import static de.tudarmstadt.ukp.inception.curation.merge.CurationTestUtils.HOST_TYPE;
import static de.tudarmstadt.ukp.inception.curation.merge.CurationTestUtils.createMultiLinkWithRoleTestTypeSystem;
import static de.tudarmstadt.ukp.inception.curation.merge.CurationTestUtils.makeLinkFS;
import static de.tudarmstadt.ukp.inception.curation.merge.CurationTestUtils.makeLinkHostFS;
import static de.tudarmstadt.ukp.inception.support.uima.AnnotationBuilder.buildAnnotation;
import static java.util.Arrays.asList;
import static org.apache.uima.fit.factory.CasFactory.createCas;
import static org.apache.uima.fit.factory.JCasFactory.createJCas;
import static org.apache.uima.fit.util.FSUtil.getFeature;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.tuple;
import static org.junit.jupiter.api.parallel.ExecutionMode.CONCURRENT;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;

import org.apache.uima.cas.CAS;
import org.apache.uima.cas.text.AnnotationFS;
import org.apache.uima.jcas.tcas.Annotation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.Execution;

import de.tudarmstadt.ukp.dkpro.core.api.lexmorph.type.pos.POS;
import de.tudarmstadt.ukp.dkpro.core.api.ner.type.NamedEntity;
import de.tudarmstadt.ukp.dkpro.core.api.segmentation.type.Token;
import de.tudarmstadt.ukp.inception.rendering.editorstate.AnnotationException;
import de.tudarmstadt.ukp.inception.schema.api.adapter.IllegalFeatureValueException;
import de.tudarmstadt.ukp.inception.schema.api.feature.LinkWithRoleModel;

@Execution(CONCURRENT)
class CasMergeSpanTest
    extends CasMergeTestBase
{
    private static final String DUMMY_USER = "dummyTargetUser";

    @Test
    void simpleCopyToEmptyTest() throws Exception
    {
        var sourceCas = createCas();
        var sourceFS = createNEAnno(sourceCas, "NN", 0, 0);

        var targetCas = createCas();
        createToken(targetCas, 0, 0);

        sut.mergeSpanAnnotation(document, DUMMY_USER, neLayer, targetCas, sourceFS);

        assertThat(targetCas.select(NamedEntity.class).coveredBy(0, 0).asList()) //
                .hasSize(1);
    }

    @Test
    void thatFailureToCopyFeaturesLeavesNoPartialSpanAndIsReported() throws Exception
    {
        // Setting the feature value fails, e.g. because the value is not in the tagset and the
        // tagset cannot be extended.
        doThrow(new IllegalFeatureValueException("Value not in tagset")) //
                .when(schemaService).createMissingTag(any(), eq("BADTAG"));

        var sourceCas = createCas();
        var sourceFS = createNEAnno(sourceCas, "BADTAG", 0, 0);

        var targetCas = createCas();
        createToken(targetCas, 0, 0);

        // The failure while copying features must be surfaced to the caller (so it is counted as
        // not-merged) rather than swallowed and reported as a successful merge.
        assertThatExceptionOfType(AnnotationException.class) //
                .isThrownBy(() -> sut.mergeSpanAnnotation(document, DUMMY_USER, neLayer, targetCas,
                        sourceFS));

        // The half-built span must have been rolled back so no partial annotation is left behind.
        assertThat(targetCas.select(NamedEntity.class).asList()) //
                .as("No partial span annotation is left behind after a failed feature copy") //
                .isEmpty();
    }

    @Test
    void thatUncheckedFailureToCopyFeaturesLeavesNoPartialSpan() throws Exception
    {
        doThrow(new IllegalStateException("Unexpected failure")) //
                .when(schemaService).createMissingTag(any(), eq("BADTAG"));

        var sourceCas = createCas();
        var sourceFS = createNEAnno(sourceCas, "BADTAG", 0, 0);

        var targetCas = createCas();
        createToken(targetCas, 0, 0);

        assertThatExceptionOfType(IllegalStateException.class) //
                .isThrownBy(() -> sut.mergeSpanAnnotation(document, DUMMY_USER, neLayer, targetCas,
                        sourceFS));

        assertThat(targetCas.select(NamedEntity.class).asList()) //
                .as("No partial span annotation is left behind after a failed feature copy") //
                .isEmpty();
    }

    @Test
    void simpleCopyToSameExistingAnnoTest() throws Exception
    {
        var sourceCas = createCas();
        var sourceType = sourceCas.getTypeSystem().getType(POS.class.getTypeName());
        var sourceFs = createPOSAnno(sourceCas, "NN", 0, 0);

        var targetCas = createCas();
        buildAnnotation(targetCas, sourceType) //
                .at(sourceFs) //
                .withFeature(POS._FeatName_PosValue,
                        getFeature(sourceFs, POS._FeatName_PosValue, String.class)) //
                .buildAndAddToIndexes();

        assertThatExceptionOfType(AnnotationException.class) //
                .isThrownBy(() -> sut.mergeSpanAnnotation(document, DUMMY_USER, posLayer, targetCas,
                        sourceFs))
                .withMessageContaining("annotation already exists");
    }

    @Test
    void simpleCopyToDiffExistingAnnoWithNoStackingTest() throws Exception
    {
        var sourceCas = createCas();
        var type = POS.class;
        var sourceFs = createPOSAnno(sourceCas, "NN", 0, 0);

        var targetCas = createCas();
        buildAnnotation(targetCas, type) //
                .at(sourceFs) //
                .withFeature(POS._FeatName_PosValue, "NE") //
                .buildAndAddToIndexes();

        sut.mergeSpanAnnotation(document, DUMMY_USER, posLayer, targetCas, sourceFs);

        assertThat(targetCas.select(type).coveredBy(0, 0).asList()) //
                .as("Target feature value should be overwritten by source feature value")
                .extracting( //
                        AnnotationFS::getBegin, //
                        AnnotationFS::getEnd, //
                        a -> getFeature(a, POS._FeatName_PosValue, String.class))
                .containsExactly(
                        tuple(0, 0, getFeature(sourceFs, POS._FeatName_PosValue, String.class)));
    }

    @Test
    void simpleCopyToDiffExistingAnnoWithStackingTest() throws Exception
    {
        neLayer.setOverlapMode(ANY_OVERLAP);

        var sourceFeature = NamedEntity._FeatName_value;
        var sourceCas = createCas();
        var sourceType = sourceCas.getTypeSystem().getType(NamedEntity.class.getTypeName());
        var sourceFs = createNEAnno(sourceCas, "NN", 0, 0);

        var targetCas = createCas();
        createToken(targetCas, 0, 0);
        var existingFs = buildAnnotation(targetCas, sourceType) //
                .at(sourceFs.getBegin(), sourceFs.getEnd()) //
                .withFeature(sourceFeature, "NE") //
                .buildAndAddToIndexes();

        sut.mergeSpanAnnotation(document, DUMMY_USER, neLayer, targetCas, sourceFs);

        assertThat(targetCas.<Annotation> select(sourceType).coveredBy(0, 0).asList()) //
                .as("Source FS should be added alongside existing FS in target") //
                .extracting( //
                        AnnotationFS::getBegin, //
                        AnnotationFS::getEnd, //
                        a -> getFeature(a, sourceFeature, String.class))
                .containsExactlyInAnyOrder( //
                        tuple(0, 0, getFeature(existingFs, sourceFeature, String.class)),
                        tuple(0, 0, getFeature(sourceFs, sourceFeature, String.class)));
    }

    @Test
    void copySpanWithSlotNoStackingTest() throws Exception
    {
        slotLayer.setOverlapMode(NO_OVERLAP);

        var sourceCas = createJCas(createMultiLinkWithRoleTestTypeSystem("f1"));
        var sourceType = sourceCas.getTypeSystem().getType(HOST_TYPE);
        var sourceFeature = sourceType.getFeatureByBaseName("f1");
        var role = "slot1";
        var sourceFs = makeLinkHostFS(sourceCas, 0, 0, sourceFeature, "A",
                makeLinkFS(sourceCas, role, 0, 0));

        var targetCas = createJCas(createMultiLinkWithRoleTestTypeSystem("f1"));
        makeLinkHostFS(targetCas, 0, 0, sourceFeature, "C", makeLinkFS(targetCas, role, 0, 0));

        sut.mergeSpanAnnotation(document, DUMMY_USER, slotLayer, targetCas.getCas(), sourceFs);

        assertThat(targetCas.select(sourceType).coveredBy(0, 0).asList()).hasSize(1);
    }

    @Test
    void copySpanWithSlotWithStackingTest() throws Exception
    {
        slotLayer.setAnchoringMode(TOKENS);
        slotLayer.setOverlapMode(ANY_OVERLAP);

        var sourceCas = createJCas(createMultiLinkWithRoleTestTypeSystem("f1"));
        var sourceType = sourceCas.getTypeSystem().getType(HOST_TYPE);
        var sourceFeature = sourceType.getFeatureByBaseName("f1");
        var role = "slot1";
        var sourceFs = makeLinkHostFS(sourceCas, 0, 0, sourceFeature, "NEW",
                makeLinkFS(sourceCas, role, 0, 0));

        var targetCas = createJCas(createMultiLinkWithRoleTestTypeSystem("f1"));
        var targetLinkFs = makeLinkFS(targetCas, role, 0, 0);
        makeLinkHostFS(targetCas, 0, 0, sourceFeature, "EXISTING", targetLinkFs);
        var targetSlotFiller = getFeature(targetLinkFs, "target", Annotation.class);

        sut.mergeSpanAnnotation(document, DUMMY_USER, slotLayer, targetCas.getCas(), sourceFs);

        assertThat(targetCas.select(sourceType).coveredBy(0, 0).asList()).hasSize(2);

        var adapter = schemaService.getAdapter(slotLayer);
        assertThat(targetCas.<Annotation> select(sourceType).coveredBy(0, 0).asList()) //
                .as("Source span added to target CAS with primitive features but without links") //
                .extracting( //
                        AnnotationFS::getBegin, //
                        AnnotationFS::getEnd, //
                        a -> getFeature(a, sourceFeature, String.class),
                        a -> adapter.getFeatureValue(slotFeature, a))
                .containsExactlyInAnyOrder( //
                        tuple(0, 0, "EXISTING",
                                asList(new LinkWithRoleModel(role, null,
                                        targetSlotFiller.getAddress()))), //
                        tuple(0, 0, "NEW", asList()));

    }

    private AnnotationFS createToken(CAS aCas, int aBegin, int aEnd)
    {
        // Ensure CAS has text if not already set
        if (aCas.getDocumentText() == null || aCas.getDocumentText().isEmpty()) {
            // Create a text buffer with actual words (not just spaces) to prevent trimming issues
            var words = "word0 word1 word2 word3 word4 word5 word6 word7 word8 word9";
            aCas.setDocumentText(words);
        }

        return buildAnnotation(aCas, Token.class) //
                .at(aBegin, aEnd) //
                .buildAndAddToIndexes();
    }

    private AnnotationFS createNEAnno(CAS aCas, String aValue, int aBegin, int aEnd)
    {
        // Ensure CAS has text if not already set
        if (aCas.getDocumentText() == null || aCas.getDocumentText().isEmpty()) {
            // Create a text buffer with actual words
            var words = "word0 word1 word2 word3 word4 word5 word6 word7 word8 word9";
            aCas.setDocumentText(words);
        }

        return buildAnnotation(aCas, NamedEntity.class) //
                .at(aBegin, aEnd) //
                .withFeature(NamedEntity._FeatName_value, aValue) //
                .buildAndAddToIndexes();
    }

    private AnnotationFS createPOSAnno(CAS aCas, String aValue, int aBegin, int aEnd)
    {
        return buildAnnotation(aCas, POS.class) //
                .at(aBegin, aEnd) //
                .withFeature(POS._FeatName_PosValue, aValue) //
                .buildAndAddToIndexes();
    }

    private AnnotationFS createFeaturelessSpan(CAS aCas, int aBegin, int aEnd)
    {
        // Ensure CAS has text if not already set
        if (aCas.getDocumentText() == null || aCas.getDocumentText().isEmpty()) {
            // Create a text buffer with actual words (not just spaces) to prevent trimming issues
            var words = "word0 word1 word2 word3 word4 word5 word6 word7 word8 word9";
            aCas.setDocumentText(words);
        }

        // Create custom FeaturelessSpan annotation
        var type = aCas.getTypeSystem().getType(featurelessSpanLayer.getName());
        var fs = aCas.createAnnotation(type, aBegin, aEnd);
        aCas.addFsToIndexes(fs);
        return fs;
    }

    @Test
    void thatFeaturelessSpanCanBeMerged() throws Exception
    {
        var sourceCas = createCas();
        var sourceFs = createFeaturelessSpan(sourceCas, 0, 5);

        var targetCas = createCas();
        createToken(targetCas, 0, 5);

        sut.mergeSpanAnnotation(document, DUMMY_USER, featurelessSpanLayer, targetCas, sourceFs);

        var type = targetCas.getTypeSystem().getType(featurelessSpanLayer.getName());
        assertThat(targetCas.select(type).coveredBy(0, 5).asList()) //
                .as("Featureless span was merged") //
                .hasSize(1);
    }

    @Test
    void thatMergingFeaturelessSpanIsRejectedIfAlreadyExists() throws Exception
    {
        var sourceCas = createCas();
        var sourceFs = createFeaturelessSpan(sourceCas, 0, 5);

        var targetCas = createCas();
        createToken(targetCas, 0, 5);
        createFeaturelessSpan(targetCas, 0, 5);

        assertThatExceptionOfType(AnnotationException.class) //
                .as("Reject merging featureless span which already exists")
                .isThrownBy(() -> sut.mergeSpanAnnotation(document, DUMMY_USER,
                        featurelessSpanLayer, targetCas, sourceFs))
                .withMessageContaining("annotation already exists");
    }

    @Test
    void thatMultipleFeaturelessSpansCanBeMerged() throws Exception
    {
        var sourceCas = createCas();
        var sourceFs1 = createFeaturelessSpan(sourceCas, 0, 5);
        var sourceFs2 = createFeaturelessSpan(sourceCas, 6, 10);

        var targetCas = createCas();
        createToken(targetCas, 0, 5);
        createToken(targetCas, 6, 10);

        sut.mergeSpanAnnotation(document, DUMMY_USER, featurelessSpanLayer, targetCas, sourceFs1);
        sut.mergeSpanAnnotation(document, DUMMY_USER, featurelessSpanLayer, targetCas, sourceFs2);

        var type = targetCas.getTypeSystem().getType(featurelessSpanLayer.getName());
        var mergedSpans = targetCas.select(type).asList();
        assertThat(mergedSpans) //
                .as("Both featureless spans were merged") //
                .hasSize(2);
        assertThat(mergedSpans) //
                .extracting(ann -> ((Annotation) ann).getBegin(),
                        ann -> ((Annotation) ann).getEnd())
                .containsExactlyInAnyOrder( //
                        tuple(0, 5), //
                        tuple(6, 10));
    }
}
