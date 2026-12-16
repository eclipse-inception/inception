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
package de.tudarmstadt.ukp.inception.remoteapi.next;

import static de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel.MANAGER;
import static java.util.stream.Collectors.toList;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

import java.lang.invoke.MethodHandles;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import de.tudarmstadt.ukp.clarin.webanno.model.PermissionLevel;
import de.tudarmstadt.ukp.clarin.webanno.webapp.remoteapi.aero.model.RResponse;
import de.tudarmstadt.ukp.clarin.webanno.webapp.remoteapi.config.RemoteApiAutoConfiguration;
import de.tudarmstadt.ukp.inception.remoteapi.Controller_ImplBase;
import de.tudarmstadt.ukp.inception.remoteapi.next.model.RPermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * <p>
 * This class is exposed as a Spring Component via
 * {@link RemoteApiAutoConfiguration#aeroPermissionController}.
 * </p>
 */
@Tag(name = "Permission Management (non-AERO)", description = "Management of project-level user permissions.")
@ConditionalOnExpression("false") // Auto-configured - avoid package scanning
@Controller
@RequestMapping(PermissionController.API_BASE)
public class PermissionController
    extends Controller_ImplBase
{
    private final static Logger LOG = LoggerFactory.getLogger(MethodHandles.lookup().lookupClass());

    @Operation(summary = "List all permissions in the given project")
    @GetMapping( //
            value = "/" + PROJECTS + "/{" + PARAM_PROJECT_ID + "}/" + PERMISSIONS, //
            produces = { APPLICATION_JSON_VALUE })
    public ResponseEntity<RResponse<List<RPermission>>> read( //
            @PathVariable(PARAM_PROJECT_ID) //
            @Schema(description = """
                    Project identifier - either the numeric project ID or the project
                    URL slug.
                    """) //
            String aProjectId)
        throws Exception
    {
        // Get project (this also ensures that it exists and that the current user can access it
        var project = getProject(aProjectId, MANAGER);

        var permissions = projectService.listProjectPermissions(project).stream() //
                .map(RPermission::new) //
                .collect(toList());

        return ResponseEntity.ok(new RResponse<>(permissions));
    }

    @Operation(summary = "List permissions for a user in the given project")
    @GetMapping( //
            value = "/" + PROJECTS + "/{" + PARAM_PROJECT_ID + "}/" + PERMISSIONS + "/{"
                    + PARAM_ANNOTATOR_ID + "}", //
            produces = { APPLICATION_JSON_VALUE })
    public ResponseEntity<RResponse<List<RPermission>>> read( //
            @PathVariable(PARAM_PROJECT_ID) //
            @Schema(description = """
                    Project identifier - either the numeric project ID or the project
                    URL slug.
                    """) //
            String aProjectId, //
            @PathVariable(PARAM_ANNOTATOR_ID) //
            @Schema(description = """
                    User to list the permissions for.
                    """) //
            String aSubjectUser)
        throws Exception
    {
        // Get project (this also ensures that it exists and that the current user can access it
        var project = getProject(aProjectId, MANAGER);

        var subjectUser = getUser(aSubjectUser);

        var permissions = projectService.listProjectPermissionLevel(subjectUser, project).stream()
                .map(RPermission::new) //
                .collect(toList());

        return ResponseEntity.ok(new RResponse<>(permissions));
    }

    @Operation(summary = "Assign roles to a user in the given project (non-AERO)")
    @PostMapping( //
            value = "/" + PROJECTS + "/{" + PARAM_PROJECT_ID + "}/" + PERMISSIONS + "/{"
                    + PARAM_ANNOTATOR_ID + "}", //
            produces = { APPLICATION_JSON_VALUE })
    public ResponseEntity<RResponse<List<RPermission>>> create( //
            @PathVariable(PARAM_PROJECT_ID) //
            @Schema(description = """
                    Project identifier - either the numeric project ID or the project
                    URL slug.
                    """) //
            String aProjectId, //
            @PathVariable(PARAM_ANNOTATOR_ID) //
            @Schema(description = """
                    User to assign the permissions to.
                    """) //
            String aSubjectUser, //
            @RequestParam(name = PARAM_ROLES, required = false) //
            @Schema(description = """
                    Project roles to assign.
                    """, //
                    allowableValues = { "ANNOTATOR", "CURATOR", "MANAGER" }) //
            List<String> aRoles)
        throws Exception
    {
        // Get project (this also ensures that it exists and that the current user can access it
        var project = getProject(aProjectId, MANAGER);

        var subjectUser = getUser(aSubjectUser);

        // An empty/absent role list is a no-op - we simply return the current permissions.
        if (aRoles != null && !aRoles.isEmpty()) {
            var roles = aRoles.stream().map(PermissionLevel::valueOf)
                    .toArray(PermissionLevel[]::new);
            projectService.assignRole(project, subjectUser, roles);
        }

        var permissions = projectService.listProjectPermissionLevel(subjectUser, project).stream()
                .map(RPermission::new) //
                .collect(toList());

        return ResponseEntity.ok(new RResponse<>(permissions));
    }

    @Operation(summary = "Revoke roles to a user in the given project")
    @DeleteMapping( //
            value = "/" + PROJECTS + "/{" + PARAM_PROJECT_ID + "}/" + PERMISSIONS + "/{"
                    + PARAM_ANNOTATOR_ID + "}", //
            produces = { APPLICATION_JSON_VALUE })
    public ResponseEntity<RResponse<List<RPermission>>> delete( //
            @PathVariable(PARAM_PROJECT_ID) //
            @Schema(description = """
                    Project identifier - either the numeric project ID or the project
                    URL slug.
                    """) //
            String aProjectId, //
            @PathVariable(PARAM_ANNOTATOR_ID) //
            @Schema(description = """
                    User to assign the permissions to.
                    """) //
            String aSubjectUser, //
            @RequestParam(name = PARAM_ROLES, required = false) //
            @Schema(description = """
                    Project roles to revoke.
                    """, //
                    allowableValues = { "ANNOTATOR", "CURATOR", "MANAGER" }) //
            List<String> aRoles)
        throws Exception
    {
        // Get project (this also ensures that it exists and that the current user can access it
        var project = getProject(aProjectId, MANAGER);

        var subjectUser = getUser(aSubjectUser);

        // An empty/absent role list is a no-op - we simply return the current permissions.
        if (aRoles != null && !aRoles.isEmpty()) {
            var roles = aRoles.stream() //
                    .map(PermissionLevel::valueOf) //
                    .toArray(PermissionLevel[]::new);
            projectService.revokeRole(project, subjectUser, roles);
        }

        var permissions = projectService.listProjectPermissionLevel(subjectUser, project).stream()
                .map(RPermission::new) //
                .collect(toList());

        return ResponseEntity.ok(new RResponse<>(permissions));
    }
}
