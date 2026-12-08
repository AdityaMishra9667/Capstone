package com.calderbridge.banking.lending;

import com.calderbridge.banking.lending.domain.CreditBand;
import com.calderbridge.banking.lending.service.BureauProperties;
import com.calderbridge.banking.lending.service.CreditBureau;
import com.calderbridge.banking.lending.service.StubCreditBureau;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StubCreditBureauTest {

    private StubCreditBureau bureau(List<String> slow, List<String> unavailable) {
        BureauProperties properties = new BureauProperties();
        properties.setSlowDelay(Duration.ofMillis(300));
        properties.setUnavailableDelay(Duration.ZERO);
        properties.setSlow(slow);
        properties.setUnavailable(unavailable);
        return new StubCreditBureau(properties);
    }

    @Test
    void theSamePersonAlwaysGetsTheSameScore_howeverTheNumberIsWritten() {
        StubCreditBureau bureau = bureau(List.of(), List.of());
        int score = bureau.check("PB184427C").score();
        assertThat(score).isEqualTo(736);
        assertThat(bureau.check("pb 18 44 27 c").score()).isEqualTo(score);
        assertThat(bureau.check("PB-18-44-27-C").score()).isEqualTo(score);
        assertThat(StubCreditBureau.score("WZ171271B")).isEqualTo(316);
    }

    @Test
    void everyScoreIsBetween300And900() {
        for (int i = 0; i < 2000; i++) {
            assertThat(StubCreditBureau.score("AB" + i + "C")).isBetween(300, 900);
        }
    }

    @Test
    void aListedNumberIsSlow_butAnswers() {
        StubCreditBureau bureau = bureau(List.of("NP348255B"), List.of());
        long started = System.nanoTime();
        CreditBureau.BureauReport report = bureau.check("NP 34 82 55 B");
        assertThat(Duration.ofNanos(System.nanoTime() - started)).isGreaterThanOrEqualTo(Duration.ofMillis(300));
        assertThat(report.score()).isBetween(300, 900);
        assertThat(report.reference()).startsWith("NGC-");
    }

    @Test
    void aListedNumberIsUnavailable_andNeverAnswers() {
        StubCreditBureau bureau = bureau(List.of(), List.of("TX372012A"));
        assertThatThrownBy(() -> bureau.check("TX372012A"))
                .isInstanceOf(CreditBureau.BureauUnavailableException.class);
    }

    @ParameterizedTest
    @CsvSource({"300, POOR", "579, POOR", "580, FAIR", "669, FAIR", "670, GOOD", "739, GOOD", "740, VERY_GOOD",
            "799, VERY_GOOD", "800, EXCELLENT", "900, EXCELLENT"})
    void bandsHaveInclusiveEdges(int score, CreditBand band) {
        assertThat(CreditBand.of(score)).isEqualTo(band);
    }

    @Test
    void aScoreOutsideTheScale_isNotABand() {
        assertThatThrownBy(() -> CreditBand.of(299)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CreditBand.of(901)).isInstanceOf(IllegalArgumentException.class);
    }
}
