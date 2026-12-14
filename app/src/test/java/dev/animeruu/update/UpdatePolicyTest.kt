package dev.animeruu.update

import org.junit.Assert.assertEquals
import org.junit.Test

class UpdatePolicyTest {

    @Test fun ciBuildNeverOffersAutoOrManual() {
        assertEquals(
            UpdateDecision.UP_TO_DATE,
            UpdatePolicy.decide("1.0.0-ci.20", 20, "2.1.0", null, manual = false),
        )
        assertEquals(
            UpdateDecision.UP_TO_DATE,
            UpdatePolicy.decide("1.0.0-ci.20", 20, "2.1.0", 18, manual = true),
        )
        assertEquals(
            UpdateDecision.UP_TO_DATE,
            UpdatePolicy.decide("1.0.0-beta.2", 9, "2.0.0", null, manual = true),
        )
    }

    @Test fun normalReleaseIsOfferedWhenCodeAndSemverAreHigher() {
        assertEquals(
            UpdateDecision.OFFER,
            UpdatePolicy.decide("2.1.0", 18, "2.2.0", 25, manual = false),
        )
    }

    @Test fun normalReleaseWithEqualCodeIsNotNewer() {
        assertEquals(
            UpdateDecision.NOT_NEWER,
            UpdatePolicy.decide("2.1.0", 18, "2.2.0", 18, manual = false),
        )
    }

    @Test fun normalReleaseWithLowerCodeIsNotNewerEvenIfSemverHigher() {
        assertEquals(
            UpdateDecision.NOT_NEWER,
            UpdatePolicy.decide("2.1.0", 18, "2.2.0", 17, manual = true),
        )
    }

    @Test fun semverOnlyIsOfferedUntilCodeIsKnown() {
        assertEquals(
            UpdateDecision.OFFER,
            UpdatePolicy.decide("2.1.0", 18, "2.2.0", null, manual = true),
        )
    }

    @Test fun sameSemverWithoutCodeIsUpToDate() {
        assertEquals(
            UpdateDecision.UP_TO_DATE,
            UpdatePolicy.decide("2.1.0", 18, "2.1.0", null, manual = false),
        )
    }

    @Test fun higherCodeButLowerSemverIsDowngradeNotOffer() {
        assertEquals(
            UpdateDecision.DOWNGRADE,
            UpdatePolicy.decide("2.1.0", 18, "2.0.0", 25, manual = true),
        )
        assertEquals(
            UpdateDecision.DOWNGRADE,
            UpdatePolicy.verifyDecision("2.1.0", 18, "2.0.0", 25),
        )
    }

    @Test fun verifyDecisionTreatsLowerOrEqualCodeAsNotNewer() {
        assertEquals(
            UpdateDecision.NOT_NEWER,
            UpdatePolicy.verifyDecision("2.1.0", 20, "2.2.0", 18),
        )
        assertEquals(
            UpdateDecision.OFFER,
            UpdatePolicy.verifyDecision("2.1.0", 18, "2.2.0", 25),
        )
    }

    @Test fun higherCodeWithUnreadableSemverIsStillOffered() {
        assertEquals(
            UpdateDecision.OFFER,
            UpdatePolicy.decide("2.1.0", 18, "release-2.2.0", 25, manual = true),
        )
    }

    @Test fun ciDetectionCoversPreReleaseSuffixAndCiString() {
        assertEquals(true, UpdatePolicy.isCiBuild("1.0.0-ci.20"))
        assertEquals(true, UpdatePolicy.isCiBuild("1.0.0-beta.3"))
        assertEquals(false, UpdatePolicy.isCiBuild("2.1.0"))
    }
}
