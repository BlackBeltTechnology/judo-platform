package hu.blackbelt.judo.platform.standalone;

/*-
 * #%L
 * JUDO Platform Standalone
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.UnexpectedRollbackException;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.transaction.NotSupportedException;
import javax.transaction.RollbackException;
import javax.transaction.Status;
import javax.transaction.SystemException;
import javax.transaction.UserTransaction;

/**
 * For components that begin and end transactions themselves, for example jobs. The calls of the DAOs join them. On Karaf they do
 * not: there the DAOs have a transaction manager of their own, and a rollback of the {@code UserTransaction} undoes nothing.
 */
final class SpringUserTransaction implements UserTransaction {

    private static final Logger log = LoggerFactory.getLogger(SpringUserTransaction.class);

    private final PlatformTransactionManager manager;
    private final ThreadLocal<TransactionStatus> current = new ThreadLocal<>();
    private final ThreadLocal<Integer> timeout = new ThreadLocal<>();

    SpringUserTransaction(final PlatformTransactionManager manager) {
        this.manager = manager;
    }

    @Override
    public void begin() throws NotSupportedException, SystemException {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new NotSupportedException("This thread already has a transaction");
        }
        final DefaultTransactionDefinition definition = new DefaultTransactionDefinition();
        if (timeout.get() != null) {
            definition.setTimeout(timeout.get());
        }
        try {
            current.set(manager.getTransaction(definition));
        } catch (TransactionException e) {
            throw failure(e);
        }
    }

    @Override
    public void commit() throws RollbackException, SystemException {
        final TransactionStatus transaction = end();
        final boolean rollback = transaction.isRollbackOnly();
        try {
            manager.commit(transaction);
        } catch (UnexpectedRollbackException e) {
            throw rolledBack(e);
        } catch (TransactionException e) {
            // many callers now call rollback(), and its error hides this one
            log.error("The transaction could not be committed", e);
            throw failure(e);
        }
        if (rollback) {
            throw rolledBack(null);
        }
    }

    @Override
    public void rollback() throws SystemException {
        try {
            manager.rollback(end());
        } catch (TransactionException e) {
            throw failure(e);
        }
    }

    @Override
    public void setRollbackOnly() {
        active().setRollbackOnly();
    }

    @Override
    public int getStatus() {
        final TransactionStatus transaction = current.get();
        if (transaction == null) {
            return TransactionSynchronizationManager.isActualTransactionActive() ? Status.STATUS_ACTIVE : Status.STATUS_NO_TRANSACTION;
        }
        return transaction.isRollbackOnly() ? Status.STATUS_MARKED_ROLLBACK : Status.STATUS_ACTIVE;
    }

    /** For the next transactions of this thread. */
    @Override
    public void setTransactionTimeout(final int seconds) {
        if (seconds > 0) {
            timeout.set(seconds);
        } else {
            timeout.remove();
        }
    }

    /** A job that ends without commit and rollback, for example with an Error, would leave its connection and its locks to the next one in this thread. */
    void rollbackAfter(final String job) {
        timeout.remove();
        if (current.get() != null) {
            log.error("The job {} did not end its transaction, it is rolled back", job);
            manager.rollback(end());
        }
    }

    private TransactionStatus active() {
        if (current.get() == null) {
            throw new IllegalStateException("This thread has not begun a transaction with UserTransaction");
        }
        return current.get();
    }

    private TransactionStatus end() {
        final TransactionStatus transaction = active();
        current.remove();
        return transaction;
    }

    private static RollbackException rolledBack(final Throwable cause) {
        final RollbackException e = new RollbackException("The transaction was rolled back");
        e.initCause(cause);
        return e;
    }

    private static SystemException failure(final TransactionException cause) {
        final SystemException e = new SystemException(cause.getMessage());
        e.initCause(cause);
        return e;
    }
}
