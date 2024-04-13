package hu.blackbelt.judo.services.healthcheck.osgi.servlet;

/*-
 * #%L
 * JUDO Services Healthcheck (for OSGi runtime)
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


import java.util.Collections;
import java.util.Date;
import java.util.List;

import org.apache.felix.hc.api.Result;
import org.apache.felix.hc.api.Result.Status;
import org.apache.felix.hc.api.execution.HealthCheckExecutionResult;
import org.apache.felix.hc.api.execution.HealthCheckMetadata;

/** Used to group execution results. */
public class CombinedExecutionResult implements HealthCheckExecutionResult {

    final List<HealthCheckExecutionResult> executionResults;
    final Result overallResult;

    public CombinedExecutionResult(List<HealthCheckExecutionResult> executionResults) {
        this(executionResults,  Result.Status.OK);
    }
    public CombinedExecutionResult(List<HealthCheckExecutionResult> executionResults, Result.Status statusForZeroResult) {
        this.executionResults = Collections.unmodifiableList(executionResults);
        Result.Status mostSevereStatus = executionResults.isEmpty() ? statusForZeroResult : Result.Status.OK;
        for (HealthCheckExecutionResult executionResult : executionResults) {
            Status status = executionResult.getHealthCheckResult().getStatus();
            if (status.ordinal() > mostSevereStatus.ordinal()) {
                mostSevereStatus = status;
            }
        }
        overallResult = new Result(mostSevereStatus, "Overall status " + mostSevereStatus);
    }

    @Override
    public Result getHealthCheckResult() {
        return overallResult;
    }

    public List<HealthCheckExecutionResult> getExecutionResults() {
        return executionResults;
    }
    @Override
    public long getElapsedTimeInMs() {
        long maxElapsed = 0;
        for(HealthCheckExecutionResult result: executionResults) {
            maxElapsed = Math.max(maxElapsed,  result.getElapsedTimeInMs());
        }
        return maxElapsed;
    }

    @Override
    public Date getFinishedAt() {
        Date latestFinishedAt = null;
        for(HealthCheckExecutionResult result: executionResults) {
            if(latestFinishedAt == null || latestFinishedAt.before(result.getFinishedAt())) {
                latestFinishedAt = result.getFinishedAt();
            }
        }
        return latestFinishedAt;
    }

    @Override
    public boolean hasTimedOut() {
        for(HealthCheckExecutionResult result: executionResults) {
            if(result.hasTimedOut()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public HealthCheckMetadata getHealthCheckMetadata() {
        throw new UnsupportedOperationException();
    }

    @Override
    public String toString() {
        return "CombinedExecutionResult [size="+executionResults.size()+" overall status=" + getHealthCheckResult().getStatus() +
                ", finishedAt=" + getFinishedAt() +
                ", elapsedTimeInMs=" + getElapsedTimeInMs() +
                ", timedOut=" + hasTimedOut() +
                "]";
    }

}
