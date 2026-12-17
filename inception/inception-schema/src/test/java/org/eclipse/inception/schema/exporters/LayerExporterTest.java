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
package org.eclipse.inception.schema.exporters;

import static java.util.Arrays.asList;
import static org.assertj.core.api.Assertions.assertThat;
import static org.eclipse.inception.model.AnchoringMode.SENTENCES;
import static org.eclipse.inception.model.AnchoringMode.SINGLE_TOKEN;
import static org.eclipse.inception.model.AnchoringMode.TOKENS;
import static org.eclipse.inception.model.OverlapMode.ANY_OVERLAP;
import static org.eclipse.inception.model.OverlapMode.NO_OVERLAP;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import org.eclipse.inception.annotation.layer.relation.api.RelationLayerSupport;
import org.eclipse.inception.export.model.ExportedProject;
import org.eclipse.inception.model.AnnotationLayer;
import org.eclipse.inception.model.Project;
import org.eclipse.inception.model.ValidationMode;
import org.eclipse.inception.schema.api.AnnotationSchemaService;
import org.eclipse.inception.schema.exporters.LayerExporter;
import org.eclipse.inception.support.WebAnnoConst;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import de.tudarmstadt.ukp.clarin.webanno.api.export.FullProjectExportRequest;
import de.tudarmstadt.ukp.clarin.webanno.api.export.ProjectExportTaskMonitor;
import de.tudarmstadt.ukp.clarin.webanno.api.export.ProjectImportRequest;

@ExtendWith(MockitoExtension.class)
public class LayerExporterTest
{
    private @Mock AnnotationSchemaService annotationService;

    private LayerExporter sut;

    private Project sourceProject;
    private Project targetProject;

    @BeforeEach
    public void setUp() throws Exception
    {
        sourceProject = Project.builder() //
                .withId(1l) //
                .withName("Test Project") //
                .build();

        targetProject = Project.builder() //
                .withId(2l) //
                .withName("Test Project") //
                .build();

        sut = new LayerExporter(annotationService);
    }

    @Test
    public void thatExportingWorks() throws Exception
    {
        when(annotationService.listAnnotationLayer(any())).thenReturn(layers(sourceProject));

        // Export the project and import it again
        // Export the project
        var exportRequest = FullProjectExportRequest.builder().withProject(sourceProject).build();
        var monitor = new ProjectExportTaskMonitor(sourceProject, null, "test",
                exportRequest.getFilenamePrefix());
        var exportedProject = new ExportedProject();
        var stage = mock(ZipOutputStream.class);

        sut.exportData(exportRequest, monitor, exportedProject, stage);

        // Import the project again
        var captor = ArgumentCaptor.forClass(AnnotationLayer.class);
        doNothing().when(annotationService).createOrUpdateLayer(captor.capture());

        var importRequest = ProjectImportRequest.builder() //
                .withCreateMissingUsers(true) //
                .withImportPermissions(true) //
                .build();
        var zipFile = mock(ZipFile.class);
        sut.importData(importRequest, targetProject, exportedProject, zipFile);

        // Check that after re-importing the exported projects, they are identical to the original
        assertThat(captor.getAllValues()) //
                .usingRecursiveFieldByFieldElementComparatorIgnoringFields("id")
                .containsExactlyInAnyOrderElementsOf(layers(targetProject));
    }

    private List<AnnotationLayer> layers(Project project)
    {
        var layer1 = new AnnotationLayer("webanno.custom.Span", "Span", WebAnnoConst.SPAN_TYPE,
                project, false, SINGLE_TOKEN, NO_OVERLAP);
        layer1.setValidationMode(ValidationMode.ALWAYS);

        var layer2 = new AnnotationLayer("webanno.custom.Span2", "Span2", WebAnnoConst.SPAN_TYPE,
                project, false, SENTENCES, NO_OVERLAP);
        layer2.setValidationMode(ValidationMode.NEVER);

        var layer3 = new AnnotationLayer("webanno.custom.Relation", "Relation",
                RelationLayerSupport.TYPE, project, true, TOKENS, ANY_OVERLAP);

        return asList(layer1, layer2, layer3);
    }

}
