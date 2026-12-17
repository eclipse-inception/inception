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
package de.tudarmstadt.ukp.inception.search.cli;

import static java.util.Arrays.asList;

import java.util.List;
import java.util.concurrent.Callable;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import de.tudarmstadt.ukp.clarin.webanno.model.Project;
import de.tudarmstadt.ukp.inception.project.api.ProjectService;
import de.tudarmstadt.ukp.inception.scheduling.LoggingTaskMonitor;
import de.tudarmstadt.ukp.inception.scheduling.SchedulingService;
import de.tudarmstadt.ukp.inception.search.ReindexTask;
import de.tudarmstadt.ukp.inception.search.SearchService;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;

@Command( //
        name = "reindex", //
        mixinStandardHelpOptions = true, //
        description = { //
                "Rebuilds the document (CAS) search indexes of all projects.", //
                "NOTE: This may take a very long time!" })
public class SearchReindexCliCommand
    implements Callable<Integer>
{
    private final static Logger LOG = LoggerFactory.getLogger("inception.cli");

    @Option(names = { "--project-slug" }, description = "Re-index only the given project")
    private String slug;

    private final ProjectService projectService;
    private final SearchService searchService;
    private final SchedulingService schedulingService;

    public SearchReindexCliCommand(ProjectService aProjectService, SearchService aSearchService,
            SchedulingService aSchedulingService)
    {
        projectService = aProjectService;
        searchService = aSearchService;
        schedulingService = aSchedulingService;
    }

    @Override
    public Integer call() throws Exception
    {
        var projects = selectProjects();

        for (var project : projects) {

            schedulingService.executeSync(ReindexTask.builder() //
                    .withProject(project) //
                    .asSystemTask() //
                    .withTrigger("CLI") //
                    .withMonitor(LoggingTaskMonitor::new) //
                    .build());
        }

        return 0;
    }

    private List<Project> selectProjects()
    {
        if (slug != null) {
            return asList(projectService.getProjectBySlug(slug));
        }

        return projectService.listProjects();
    }
}
