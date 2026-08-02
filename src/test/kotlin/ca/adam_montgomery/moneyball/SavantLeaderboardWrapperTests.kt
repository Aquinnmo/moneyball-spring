package ca.adam_montgomery.moneyball

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.web.client.RestTemplate

class SavantLeaderboardWrapperTests {
    private val wrapper = SavantLeaderboardWrapper(RestTemplate())

    @Test
    fun `parses batter CSV header variant`() {
        val csv = "﻿\"last_name, first_name\",\"player_id\",\"year\",\"pa\",\"bip\",\"ba\",\"est_ba\"," +
            "\"est_ba_minus_ba_diff\",\"slg\",\"est_slg\",\"est_slg_minus_slg_diff\",\"woba\",\"est_woba\"," +
            "\"est_woba_minus_woba_diff\"\n" +
            "\"Ohtani, Shohei\",\"660271\",\"2024\",\"731\",\"479\",0.31,0.31,0,0.646,0.672,-0.026,0.431,0.444,-0.013\n"

        val batters = wrapper.parseBatterCsv(csv, 2024)

        assertEquals(1, batters.size)
        val b = batters.single()
        assertEquals(660271, b.playerId)
        assertEquals("Ohtani, Shohei", b.name)
        assertEquals(2024, b.year)
        assertEquals(731, b.pa)
        assertEquals(479, b.bip)
        assertEquals(0.31, b.ba, 0.0001)
        assertEquals(0.31, b.estBa, 0.0001)
        assertEquals(0.646, b.slg, 0.0001)
        assertEquals(0.431, b.woba, 0.0001)
        assertEquals(-0.013, b.wobaMinusEstWobaDiff, 0.0001)
    }

    @Test
    fun `parses pitcher CSV header variant with era columns`() {
        val csv = "﻿\"last_name, first_name\",\"player_id\",\"year\",\"pa\",\"bip\",\"ba\",\"est_ba\"," +
            "\"est_ba_minus_ba_diff\",\"slg\",\"est_slg\",\"est_slg_minus_slg_diff\",\"woba\",\"est_woba\"," +
            "\"est_woba_minus_woba_diff\",\"era\",\"xera\",\"era_minus_xera_diff\"\n" +
            "\"Webb, Logan\",\"657277\",\"2024\",\"841\",\"617\",0.258,0.27,-0.012,0.355,0.421,-0.066,0.288,0.325," +
            "-0.037,\"3.47\",\"4.34\",\"-0.866\"\n"

        val pitchers = wrapper.parsePitcherCsv(csv, 2024)

        assertEquals(1, pitchers.size)
        val p = pitchers.single()
        assertEquals(657277, p.playerId)
        assertEquals("Webb, Logan", p.name)
        assertEquals(841, p.pa)
        assertEquals(0.258, p.ba, 0.0001)
        assertEquals(3.47, p.era, 0.0001)
        assertEquals(4.34, p.xEra, 0.0001)
        assertEquals(-0.866, p.eraMinusXEraDiff, 0.0001)
    }

    @Test
    fun `merges batter-team and pitcher-team CSVs by team_id`() {
        val batterTeamCsv = "﻿\"team\",\"team_id\",\"year\",\"pa\",\"bip\",\"ba\",\"est_ba\"," +
            "\"est_ba_minus_ba_diff\",\"slg\",\"est_slg\",\"est_slg_minus_slg_diff\",\"woba\",\"est_woba\"," +
            "\"est_woba_minus_woba_diff\"\n" +
            "\"Dodgers\",\"LAD\",\"2024\",\"6255\",\"4247\",0.258,0.252,0.006,0.446,0.444,0.002,0.337,0.338,-0.001\n"
        val pitcherTeamCsv = "﻿\"team\",\"team_id\",\"year\",\"pa\",\"bip\",\"ba\",\"est_ba\"," +
            "\"est_ba_minus_ba_diff\",\"slg\",\"est_slg\",\"est_slg_minus_slg_diff\",\"woba\",\"est_woba\"," +
            "\"est_woba_minus_woba_diff\"\n" +
            "\"Dodgers\",\"LAD\",\"2024\",\"6100\",\"4100\",0.24,0.231,0.009,0.4,0.39,0.01,0.3,0.29,0.01\n"

        val teams = wrapper.parseTeamCsv(batterTeamCsv, pitcherTeamCsv, 2024)

        assertEquals(1, teams.size)
        val t = teams.single()
        assertEquals("Dodgers", t.team)
        assertEquals("LAD", t.teamAbbreviation)
        assertEquals(0.258, t.ba, 0.0001) // batting rates come from batter-team
        assertEquals(6255, t.pa)
        assertEquals(0.24, t.baAllowed, 0.0001) // allowed rates come from pitcher-team
        assertEquals(0.231, t.estBaAllowed, 0.0001)
        assertEquals(0.29, t.estWobaAllowed, 0.0001)
        assertEquals(6100, t.paAllowed)
    }
}
