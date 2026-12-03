package com.ruoyi.common.core.redis;

/** Keeps security-sensitive writes fenced until their transaction has completed. */
public interface SecurityMutationFence
{
    Mutation beginUserMutation(Long... userIds);

    Mutation beginPolicyMutation();

    interface Mutation extends AutoCloseable
    {
        @Override
        void close();
    }
}
