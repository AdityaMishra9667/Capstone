package com.calderbridge.banking.lending.service;

/**
 * The credit reference agency. The real bureau's credentials have never been issued, so the application runs
 * against {@link StubCreditBureau}. A real client would implement this interface and nothing else would change.
 */
public interface CreditBureau {

    /**
     * Scores one person by their National Insurance number.
     *
     * @throws BureauUnavailableException when the bureau does not answer, or answers with nothing
     */
    BureauReport check(String nationalInsuranceNumber);

    /** A score from 300 to 900, and the bureau's own reference for the search. */
    record BureauReport(int score, String reference) {
    }

    class BureauUnavailableException extends RuntimeException {

        public BureauUnavailableException(String message) {
            super(message);
        }
    }
}
