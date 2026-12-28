package com.devsync.domain.enums;

/**
 * User roles within the DevSync platform.
 * TEAM_LEAD: can create groups, approve members, assign tasks, generate invites.
 * MEMBER:    can join groups via invite, log activities, view team activity.
 */
public enum Role {
    TEAM_LEAD,
    MEMBER
}
