package com.sonet.bpm.config;

public class CommonVariables {

  // JIRA CONSTANT
  public static String JIRA_PROJECT_ID = "projectId";
  public static String JIRA_ISSUE_ID = "issueId";
  public static String JIRA_PARENT_ISSUE_ID = "parentIssueId";
  public static String JIRA_ISSUE_STATUS = "issueStatus";
  public static String JIRA_ISSUE_STATUS_TIMEOUT = "issueStatusTimeOut";
  public static String JIRA_WORK_STEP = "workCode";
  public static String JIRA_TASK_TITLE = "taskTitle";
  public static String JIRA_TASK_KEY = "jiraTaskKey";
  public static String JIRA_DESCRIPTION = "guidance";
  public static String JIRA_ASSIGNEE_CONFIGURATION = "assigneeConfiguration";
  public static String PROCESS_INSTANCE_CLIENT_ID = "processInstanceClientId";
  public static String PROCESS_INSTANCE_ID = "processInstanceId";
  public static String JIRA_ASSIGNEE_NAME = "assignee";
  public static String JIRA_ASSIGNEE_APPROVE_NAME = "approver";
  public static String JIRA_APPROVAL_NOTE = "approveNote";
  public static String JIRA_APPROVAL_RESULT = "approverResults";
  public static String JIRA_APPROVAL_RESULT_OK = "totalApproved";
  public static String JIRA_APPROVAL_RESULT_NOK = "totalRejected";
  public static String JIRA_APPROVAL_TIMEOUT = "totalTimeout";
  public static String ISSUE_FROM_STATUS = "fromString";
  public static String ISSUE_TO_STATUS = "toString";

  public static String WEBHOOK_EVENT = "webhookEvent";

  public static String NOTIFICATION_MESSAGE_TEMPLATE = "messageTemplate";
  public static String NOTIFICATION_PARTICIPANTS = "participants";
  public static String NOTIFICATION_METHOD = "notificationMethod";

  // NOTIFICATION CONSTANT
  public static final String NOTIFICATION_METHOD_SMS = "SMS";
  public static final String NOTIFICATION_METHOD_EMAIL = "EMAIL";
  public static final String NOTIFICATION_METHOD_SIGNET = "SIGNET";
  public static final String NOTIFICATION_METHOD_TELEGRAM = "TELEGRAM";

  // ISSUES CONSTANT
  public static final String ISSUE_ID = "jiraTaskId";
  public static final String ISSUE_KEY = "issueKey";
}
