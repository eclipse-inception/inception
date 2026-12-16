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
package de.tudarmstadt.ukp.clarin.webanno.security;

import java.util.List;
import java.util.Set;

import org.apache.wicket.validation.ValidationError;

import de.tudarmstadt.ukp.clarin.webanno.security.model.Authority;
import de.tudarmstadt.ukp.clarin.webanno.security.model.Role;
import de.tudarmstadt.ukp.clarin.webanno.security.model.User;

/**
 * Provide methods for user management such as create, update, list users
 */
public interface UserDao
{
    static final String PROP_RESTORE_DEFAULT_ADMIN_ACCOUNT = "restoreDefaultAdminAccount";

    static final String SPEL_IS_ADMIN_ACCOUNT_RECOVERY_MODE = "('${"
            + PROP_RESTORE_DEFAULT_ADMIN_ACCOUNT + ":false}' != 'false')";

    static final String ADMIN_DEFAULT_USERNAME = "admin";

    @Deprecated
    static final String EMPTY_PASSWORD = "";

    static final String NO_PASSWORD = null;

    /**
     * @deprecated Use {@link #getSessionOwner()}
     * @return session owner
     */
    @Deprecated
    User getCurrentUser();

    User getSessionOwner();

    /**
     * @deprecated Use {@link #getSessionOwnerName()}
     * @return the name of the current user
     */
    @Deprecated
    String getCurrentUsername();

    String getSessionOwnerName();

    boolean isCurrentUserAdmin();

    /**
     * Create a new {@link User}
     * 
     * @param aUser
     *            the user to create.
     * @return the user.
     */
    User create(User aUser);

    /**
     * Update existing {@link User}
     * 
     * @param aUser
     *            the user.
     * @return the user.
     */
    User update(User aUser);

    /**
     * check if a user with this username exists
     * 
     * @param aUsername
     *            the username.
     * @return if the user exists.
     */
    boolean exists(final String aUsername);

    /**
     * delete a user using the username (currently disabled, 1.0.0)
     * 
     * @param aUsername
     *            the username.
     * @return how many users were deleted.
     */
    int delete(String aUsername);

    /**
     * delete this {@link User}
     * 
     * @param aUser
     *            the user.
     */
    void delete(User aUser);

    int deleteAllUsersFromRealm(String aString);

    List<User> listAllUsersFromRealm(String aString);

    List<User> listAllUsersFromRealm(Realm aRealm);

    /**
     * get a {@link User} using a username
     * 
     * @param aUsername
     *            the username.
     * @return the user or {@code null} if the user does not exist
     */
    User get(String aUsername);

    User getUserOrCurationUser(String aUsername);

    User getCurationUser();

    User getInitialCasUser();

    User getUserByRealmAndUiName(Realm aRealm, String aUiName);

    User getUserByRealmAndUiName(String aRealm, String aUiName);

    /**
     * @return all users in the system
     */
    List<User> list();

    List<User> listEnabledUsers();

    List<User> listDisabledUsers();

    /**
     * @return the roles of a user, globally we will have ROLE_ADMIN and ROLE_USER
     *
     * @param user
     *            the {@link User} object
     */
    List<Authority> listAuthorities(User user);

    /**
     * @param aUser
     *            a user
     * @return if the user has global administrator permissions.
     */
    boolean isAdministrator(User aUser);

    /**
     * @param aUser
     *            a user
     * @return if the user has the permission to create projects.
     */
    boolean isProjectCreator(User aUser);

    Set<String> getRoles(User aUser);

    /**
     * @return the roles of the given user as currently committed to the database, ignoring any
     *         not-yet-flushed in-memory changes. Useful for diffing pre/post state of an
     *         in-progress update.
     */
    Set<Role> getCommittedRoles(String aUsername);

    /**
     * @return the number of enabled users
     */
    long countEnabledUsers();

    List<String> listRealms();

    boolean hasRole(User aUser, Role aRole);

    /**
     * @param aPassword
     *            a password.
     * @return if the given value meets the password policy.
     */
    boolean isValidPassword(String aPassword);

    /**
     * @param aName
     *            a name.
     * @return if the name meets the user name policy.
     */
    boolean isValidUsername(String aName);

    /**
     * @param aName
     *            a name.
     * @return if the name meets the user name policy.
     */
    boolean isValidUiName(String aName);

    /**
     * @param aEMail
     *            an e-mail address.
     * @return if the name meets the user name policy.
     */
    boolean isValidEmail(String aEMail);

    List<ValidationError> validatePassword(String aPassword);

    List<ValidationError> validateUsername(String aName);

    List<ValidationError> validateEmail(String aEMail);

    List<ValidationError> validateUiName(String aName);

    /**
     * Users that are bound to a project (i.e. the realm is set) or which are external users (i.e.
     * they have an empty password) cannot change their password.
     * 
     * @param aUser
     *            a user
     * @return if the user can change their password.
     */
    boolean canChangePassword(User aUser);

    boolean isProfileSelfServiceAllowed(User aUser);

    boolean isEmpty();

    boolean isAdminAccountRecoveryMode();

    static boolean userHasNoPassword(User aUser)
    {
        return isNoOrEmptyPassword(aUser.getPassword());
    }

    static boolean isNoOrEmptyPassword(String aPassword)
    {
        return LegacyEmptyPasswordChecker.isEmptyOrNull(aPassword);
    }
}
