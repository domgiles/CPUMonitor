package com.dom.cpumonitor;

import com.jcraft.jsch.*;

/**
 * Three tries, five seconds apart, and then it is up to the user. Failures that would only repeat aren't retried
 * at all: a wrong password in particular, as trying it again can lock the account.
 */
final class RetryPolicy {
    static final int ATTEMPTS=3;
    static final long DELAY_MILLIS=5000;
    private RetryPolicy() { }

    static boolean isRetryable(Exception failure) {
        if(ErrorReporter.isLogin(failure) || ErrorReporter.isPassphrase(failure)) return false;
        if(failure instanceof java.security.GeneralSecurityException || failure instanceof ConfigurationException || failure instanceof IllegalArgumentException) return false;
        if(failure instanceof CollectionException collection) return !collection.permanent();
        if(failure instanceof JSchHostKeyException || failure instanceof JSchAlgoNegoFailException) return false;
        String message=failure instanceof JSchException ? String.valueOf(failure.getMessage()) : "";
        return !message.contains("privatekey") && !message.contains("PrivateKey");
    }

    /** Counts the tries at one host. A connection that was working and drops gets the full number again. */
    static final class Tries {
        private boolean working;
        private int failed;
        void worked() { working=true; failed=0; }
        /** Somebody asked for a fresh set of tries. */
        void reset() { working=false; failed=0; }
        /** Whether to try again after this failure. */
        boolean again(Exception failure) {
            if(working) working=false; else failed++;
            return isRetryable(failure) && failed<ATTEMPTS;
        }
        /** The number of the next try, from 1. */
        int next() { return failed+1; }
    }
}
