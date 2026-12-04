package com.ruoyi.common.core.redis;

/** Keeps security-sensitive writes fenced until their transaction has completed. */
public interface SecurityMutationFence
{
    Mutation beginUserMutation(Long... userIds);

    Mutation beginPolicyMutation();

    interface Mutation extends AutoCloseable
    {
        /**
         * Records normal completion after every intended persistence write has returned.
         * Without an actual transaction, every nested scope must acknowledge success before
         * its close; an unacknowledged scope leaves the complete owned fence pending.
         * Actual transactions remain fenced until their confirmed completion callback.
         */
        void markSuccessful();

        @Override
        void close();
    }
}
