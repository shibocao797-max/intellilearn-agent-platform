package com.ruoyi.common.exception;

/** Carries the workspace protocol's matching HTTP and application status. */
public final class WorkspaceException extends RuntimeException
{
    private final int status;

    public WorkspaceException(int status, String message)
    {
        super(message);
        this.status = status;
    }

    public int getStatus()
    {
        return status;
    }
}
