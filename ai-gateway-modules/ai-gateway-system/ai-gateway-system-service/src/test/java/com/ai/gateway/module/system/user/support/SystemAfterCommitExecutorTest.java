package com.ai.gateway.module.system.user.support;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 提交后执行器测试，验证提交执行、回滚不执行和缺少事务明确失败。
 */
class SystemAfterCommitExecutorTest {
    /** 清理线程事务状态。 */
    @AfterEach
    void tearDown() {
        TransactionSynchronizationManager.clear();
    }

    /** 动作在提交前不得执行，afterCommit 后必须同步执行。 */
    @Test
    void execute_shouldRunOnlyAfterCommit() {
        beginTransactionSynchronization();
        AtomicBoolean executed = new AtomicBoolean();

        new SystemAfterCommitExecutor().execute(() -> executed.set(true));

        assertFalse(executed.get());
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(TransactionSynchronization::afterCommit);
        assertTrue(executed.get());
    }

    /** 回滚完成不得触发提交后动作。 */
    @Test
    void execute_shouldNotRunAfterRollback() {
        beginTransactionSynchronization();
        AtomicBoolean executed = new AtomicBoolean();

        new SystemAfterCommitExecutor().execute(() -> executed.set(true));
        TransactionSynchronizationManager.getSynchronizations()
                .forEach(item -> item.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));

        assertFalse(executed.get());
    }

    /** 缺少活动事务时不得立即执行形成伪提交语义。 */
    @Test
    void execute_shouldRejectMissingTransaction() {
        assertThrows(IllegalStateException.class,
                () -> new SystemAfterCommitExecutor().execute(() -> { }));
    }

    /** 初始化与 Spring 事务管理器一致的同步上下文。 */
    private void beginTransactionSynchronization() {
        TransactionSynchronizationManager.setActualTransactionActive(true);
        TransactionSynchronizationManager.initSynchronization();
    }
}
