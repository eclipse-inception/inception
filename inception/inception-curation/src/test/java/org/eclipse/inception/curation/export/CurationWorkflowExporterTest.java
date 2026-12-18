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
package org.eclipse.inception.curation.export;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import org.eclipse.inception.curation.export.CurationWorkflowExporter;
import org.eclipse.inception.curation.merge.strategy.ThresholdBasedMergeStrategyFactory;
import org.eclipse.inception.curation.merge.strategy.ThresholdBasedMergeStrategyFactoryImpl;
import org.eclipse.inception.curation.merge.strategy.ThresholdBasedMergeStrategyTraits;
import org.eclipse.inception.curation.model.CurationWorkflow;
import org.eclipse.inception.curation.service.CurationService;
import org.eclipse.inception.export.model.ExportedProject;
import org.eclipse.inception.model.Project;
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
public class CurationWorkflowExporterTest
{
    private @Mock CurationService curationService;
    private Project sourceProject;
    private Project targetProject;

    private CurationWorkflowExporter sut;

    private ThresholdBasedMergeStrategyFactory factory;

    @BeforeEach
    public void setUp()
    {
        sourceProject = Project.builder() //
                .withId(1l) //
                .withName("Test Project") //
                .build();

        targetProject = Project.builder() //
                .withId(2l) //
                .withName("Test Project") //
                .build();

        sut = new CurationWorkflowExporter(curationService);

        factory = new ThresholdBasedMergeStrategyFactoryImpl();
    }

    @Test
    public void thatExportingWorks() throws Exception
    {
        when(curationService.readOrCreateCurationWorkflow(any()))
                .thenReturn(curationWorkflow(sourceProject));

        // Export the project
        var exportRequest = FullProjectExportRequest.builder().withProject(sourceProject).build();
        var monitor = new ProjectExportTaskMonitor(sourceProject, null, "test",
                exportRequest.getFilenamePrefix());
        var exportedProject = new ExportedProject();
        var stage = mock(ZipOutputStream.class);

        sut.exportData(exportRequest, monitor, exportedProject, stage);

        reset(curationService);

        // Import the project again
        var captor = ArgumentCaptor.forClass(CurationWorkflow.class);
        doNothing().when(curationService).createOrUpdateCurationWorkflow(captor.capture());

        var importRequest = ProjectImportRequest.builder() //
                .withCreateMissingUsers(true) //
                .withImportPermissions(true) //
                .build();
        var zipFile = mock(ZipFile.class);
        sut.importData(importRequest, targetProject, exportedProject, zipFile);

        // Export the project and import it again
        // Check that after re-importing the exported projects, they are identical to the original
        assertThat(captor.getAllValues()) //
                .usingRecursiveFieldByFieldElementComparator() //
                .containsExactly(curationWorkflow(targetProject));
    }

    private CurationWorkflow curationWorkflow(Project aProject)
    {
        var curationWorkflow = new CurationWorkflow();
        curationWorkflow.setProject(aProject);
        curationWorkflow.setMergeStrategy(factory.getId());
        factory.writeTraits(curationWorkflow, new ThresholdBasedMergeStrategyTraits());
        return curationWorkflow;
    }
}
