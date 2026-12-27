package com.example.data

import com.example.model.CommissionerDecision
import com.example.model.DecisionCategory
import com.example.model.DecisionOption

object InitialEventsData {

  fun decisionPool(week: Int): List<CommissionerDecision> = listOf(
    CommissionerDecision(
      id = "crisis_rival_poach",
      title = "Rival Tour $100M Poaching Offer",
      description = "A sovereign-backed breakaway league has quietly offered $100M guaranteed contracts to three of your biggest Golf & Tennis marquee draws.",
      category = DecisionCategory.RIVAL_TOUR,
      weekCreated = week,
      options = listOf(
        DecisionOption(
          id = "counter_equity", label = "Launch $4.5M Loyalty Equity Pool",
          summary = "Matches star ambition and slams the door on breakaway rumors.",
          treasuryDelta = -4_500_000L, approvalDelta = 8, moraleDelta = 10, rivalTourTemptationDelta = -22, prestigeDelta = 4,
          newsHeadline = "Gilded Tour counters rival raid with landmark player equity pool"
        ),
        DecisionOption(
          id = "ban_defectors", label = "Enforce Lifetime Major Suspensions",
          summary = "Protects brand leverage in court, but triggers locker-room anger.",
          treasuryDelta = -800_000L, approvalDelta = -3, moraleDelta = -10, rivalTourTemptationDelta = 14, prestigeDelta = 2,
          newsHeadline = "Commission threatens strict ban on breakaway tour signatories"
        )
      )
    ),
    CommissionerDecision(
      id = "crisis_ball_rollback",
      title = "Golf Ball Rollback Equipment Dispute",
      description = "Classic links committees demand a shorter-flying championship ball to protect historic par-4s; clubmakers and big hitters strongly object.",
      category = DecisionCategory.INTEGRITY,
      weekCreated = week,
      options = listOf(
        DecisionOption(
          id = "bifurcate_majors", label = "Adopt Rollback for Majors Only",
          summary = "Preserves shot-making heritage while sparing manufacturers total disruption.",
          treasuryDelta = -600_000L, approvalDelta = 5, moraleDelta = -6, rivalTourTemptationDelta = 8, prestigeDelta = 5,
          newsHeadline = "Rollback championship ball ratified for all Golf Majors"
        ),
        DecisionOption(
          id = "keep_current_ball", label = "Keep Modern Equipment Standards",
          summary = "Delights sponsors and bombers, though traditionalists grumble.",
          treasuryDelta = 1_500_000L, approvalDelta = 2, moraleDelta = 6, rivalTourTemptationDelta = -6, prestigeDelta = -2,
          newsHeadline = "Equipment freeze approved; manufacturers pledge record sponsor bonus"
        )
      )
    ),
    CommissionerDecision(
      id = "crisis_slow_play",
      title = "Slow Play Stroke-Penalty Firestorm",
      description = "A Sunday leader stalled 6 minutes over a crucial approach shot, pushing broadcast windows off air. Pundits demand instant stroke penalties.",
      category = DecisionCategory.BROADCAST,
      weekCreated = week,
      options = listOf(
        DecisionOption(
          id = "enforce_clock", label = "Strict 35-Second Shot Clock",
          summary = "Boosts TV pacing and rights value, rattling meticulous veterans.",
          treasuryDelta = 1_200_000L, approvalDelta = 5, moraleDelta = -5, rivalTourTemptationDelta = 5, prestigeDelta = 2,
          newsHeadline = "Zero-tolerance shot clock reshapes championship Sundays"
        ),
        DecisionOption(
          id = "quiet_warnings", label = "Two-Strike Warning Protocol",
          summary = "Maintains player trust with modest pace improvements.",
          treasuryDelta = 300_000L, approvalDelta = 2, moraleDelta = 4, rivalTourTemptationDelta = -3, prestigeDelta = 1,
          newsHeadline = "Commission adopts diplomatic two-strike pace-of-play rules"
        )
      )
    ),
    CommissionerDecision(
      id = "crisis_umpire_fixing",
      title = "Chair Umpire Match-Fixing Inquiry",
      description = "Unusual in-play wagering alerts surfaced during a Tennis Masters match involving a veteran chair umpire. Investigators await your directive.",
      category = DecisionCategory.INTEGRITY,
      weekCreated = week,
      options = listOf(
        DecisionOption(
          id = "independent_audit", label = "Suspend & Launch Full Audit ($1.4M)",
          summary = "Transparently shields tour integrity and reassures global broadcasters.",
          treasuryDelta = -1_400_000L, approvalDelta = 7, moraleDelta = 3, rivalTourTemptationDelta = -5, prestigeDelta = 5,
          newsHeadline = "Independent integrity audit wins sweeping praise across Tennis"
        ),
        DecisionOption(
          id = "internal_review", label = "Handle Quietly In-House",
          summary = "Saves PR spend short-term, but risks leaking a bigger credibility storm.",
          treasuryDelta = -200_000L, approvalDelta = -6, moraleDelta = -4, rivalTourTemptationDelta = 6, prestigeDelta = -4,
          newsHeadline = "Critics question transparency after quiet handling of umpire probe"
        )
      )
    ),
    CommissionerDecision(
      id = "crisis_hawkeye_failure",
      title = "Hawk-Eye Failure at a Grand Slam",
      description = "Electronic line-calling crashed mid-match on Centre Court during a decisive tiebreak. Crowds are roaring and players refuse to continue without clarity.",
      category = DecisionCategory.VENUE_OPS,
      weekCreated = week,
      options = listOf(
        DecisionOption(
          id = "manual_judges", label = "Deploy Emergency Line Judges",
          summary = "Resumes play swiftly with classic human officiating and backup feeds.",
          treasuryDelta = -750_000L, approvalDelta = 4, moraleDelta = 2, rivalTourTemptationDelta = -2, prestigeDelta = 2,
          newsHeadline = "Veteran line judges rescue Slam tiebreak after optical outage"
        ),
        DecisionOption(
          id = "suspend_match", label = "Halt Play Until Full Reboot ($350K)",
          summary = "Guarantees pinpoint fairness but infuriates prime-time broadcast desks.",
          treasuryDelta = -350_000L, approvalDelta = -3, moraleDelta = 4, rivalTourTemptationDelta = 0, prestigeDelta = 1,
          newsHeadline = "Center Court pauses 90 minutes during high-stakes tiebreak reboot"
        )
      )
    ),
    CommissionerDecision(
      id = "crisis_monday_finish",
      title = "Rain-Delayed Monday Major Finish",
      description = "Torrential storms flooded the final day of a flagship Major. Moving to Monday loses millions in TV eyeballs unless you finance emergency recovery.",
      category = DecisionCategory.VENUE_OPS,
      weekCreated = week,
      options = listOf(
        DecisionOption(
          id = "emergency_crew", label = "Hire 24/7 SubAir & Recovery Crew",
          summary = "Clears surfaces overnight for a thrilling Sunday golden-hour finish.",
          treasuryDelta = -1_100_000L, approvalDelta = 6, moraleDelta = 3, rivalTourTemptationDelta = -3, prestigeDelta = 4,
          newsHeadline = "Heroic overnight turf recovery saves flagship Major broadcast"
        ),
        DecisionOption(
          id = "monday_morning", label = "Push Championship to Monday",
          summary = "Preserves cash reserve, though fans and networks feel deflated.",
          treasuryDelta = 250_000L, approvalDelta = -4, moraleDelta = -2, rivalTourTemptationDelta = 3, prestigeDelta = -2,
          newsHeadline = "Storm forces rare Monday championship finish at flagship estate"
        )
      )
    ),
    CommissionerDecision(
      id = "crisis_dress_code",
      title = "Clubhouse Dress-Code Protest",
      description = "A top young draw wore custom streetwear during a heritage club media day, sparking outrage from traditionalist board members and viral youth support.",
      category = DecisionCategory.INTEGRITY,
      weekCreated = week,
      options = listOf(
        DecisionOption(
          id = "relax_policy", label = "Modernize Media-Day Guidelines",
          summary = "Wins Gen-Z sponsorship interest and energizes locker-room morale.",
          treasuryDelta = 900_000L, approvalDelta = 2, moraleDelta = 7, rivalTourTemptationDelta = -6, prestigeDelta = 1,
          newsHeadline = "Tour relaxes heritage media attire rules amid surging youth ratings"
        ),
        DecisionOption(
          id = "enforce_blazers", label = "Enforce Classic Whites & Blazers",
          summary = "Protects timeless exclusivity and calms founding club governors.",
          treasuryDelta = -150_000L, approvalDelta = 4, moraleDelta = -5, rivalTourTemptationDelta = 5, prestigeDelta = 4,
          newsHeadline = "Board upholds strict historic dress codes despite player pushback"
        )
      )
    ),
    CommissionerDecision(
      id = "crisis_union_strike",
      title = "Player Union Purse-Split Strike",
      description = "Athletes threaten a unified boycott unless the league raises the player share of broadcast & hospitality revenue by 12% immediately.",
      category = DecisionCategory.PLAYER_RELATIONS,
      weekCreated = week,
      options = listOf(
        DecisionOption(
          id = "raise_split", label = "Guarantee +12% Purse Share ($3.2M)",
          summary = "Averts strike, cements peace, and sharply cuts rival tour temptation.",
          treasuryDelta = -3_200_000L, approvalDelta = 6, moraleDelta = 12, rivalTourTemptationDelta = -18, prestigeDelta = 3,
          newsHeadline = "Historic revenue-sharing pact averts Golf & Tennis player strike"
        ),
        DecisionOption(
          id = "hold_firm", label = "Freeze Split & Threaten Fines",
          summary = "Saves short-term treasury cash but invites a public labor feud.",
          treasuryDelta = 0L, approvalDelta = -7, moraleDelta = -12, rivalTourTemptationDelta = 16, prestigeDelta = -3,
          newsHeadline = "Bitter labor stalemate shakes Gilded Tour as boycott rumors swirl"
        )
      )
    ),
    CommissionerDecision(
      id = "crisis_turf_blight",
      title = "Sudden Turf Blight Before Major",
      description = "An unexpected fungal blight threatens three championship greens and the grass baseline just days before international cameras arrive.",
      category = DecisionCategory.VENUE_OPS,
      weekCreated = week,
      options = listOf(
        DecisionOption(
          id = "re_sod", label = "Overnight Air-Freighted Re-Sod ($1.6M)",
          summary = "Restores carpet-like perfection for global broadcast close-ups.",
          treasuryDelta = -1_600_000L, approvalDelta = 5, moraleDelta = 4, rivalTourTemptationDelta = -2, prestigeDelta = 4,
          newsHeadline = "Flawless emergency re-sod saves Major turf just 48 hours before tee-off"
        ),
        DecisionOption(
          id = "paint_play", label = "Patch & Firm Up Playing Conditions",
          summary = "Economical fix, though erratic bounces test athlete composure.",
          treasuryDelta = -250_000L, approvalDelta = -4, moraleDelta = -5, rivalTourTemptationDelta = 3, prestigeDelta = -3,
          newsHeadline = "Patchy championship greens spark player frustration on opening day"
        )
      )
    ),
    CommissionerDecision(
      id = "crisis_viral_outburst",
      title = "Star Outburst Goes Viral",
      description = "A top-5 seed launched a heated tirade against tournament officials during a live microphone feed, igniting headlines worldwide.",
      category = DecisionCategory.PLAYER_RELATIONS,
      weekCreated = week,
      options = listOf(
        DecisionOption(
          id = "heavy_fine", label = "Issue $250K Fine & Formal Apology",
          summary = "Upholds decorum and official respect; star's camp fumes privately.",
          treasuryDelta = 250_000L, approvalDelta = 3, moraleDelta = -4, rivalTourTemptationDelta = 6, prestigeDelta = 2,
          newsHeadline = "Commission levies record conduct fine after live broadcast tirade"
        ),
        DecisionOption(
          id = "private_counsel", label = "Private Warning & Charity Pledge",
          summary = "Turns controversy into goodwill while keeping star happy.",
          treasuryDelta = -100_000L, approvalDelta = 1, moraleDelta = 4, rivalTourTemptationDelta = -4, prestigeDelta = 1,
          newsHeadline = "Reconciliatory charity pledge closes chapter on viral outburst"
        )
      )
    ),
    CommissionerDecision(
      id = "crisis_heat_wave",
      title = "Extreme Heat Warning on Centre Court",
      description = "Court-level temperatures hit 112°F (44°C). Medical directors urge an emergency cooling break and shifted twilight broadcast slots.",
      category = DecisionCategory.PLAYER_RELATIONS,
      weekCreated = week,
      options = listOf(
        DecisionOption(
          id = "twilight_shift", label = "Shift Matches to Twilight ($700K)",
          summary = "Prioritizes athlete safety and produces electric evening drama.",
          treasuryDelta = -700_000L, approvalDelta = 6, moraleDelta = 8, rivalTourTemptationDelta = -5, prestigeDelta = 3,
          newsHeadline = "Twilight heat-safety schedule delivers thrilling night sessions"
        ),
        DecisionOption(
          id = "play_through", label = "Keep Noon Slots w/ Extra Ice Towels",
          summary = "Avoids broadcast penalties, raising fatigue and criticism.",
          treasuryDelta = 100_000L, approvalDelta = -5, moraleDelta = -8, rivalTourTemptationDelta = 6, prestigeDelta = -2,
          newsHeadline = "Players blast midday heat conditions during grueling three-setters"
        )
      )
    ),
    CommissionerDecision(
      id = "crisis_gambling_sponsor",
      title = "Sportsbook Mega-Deal Ethics Debate",
      description = "An offshore sports-betting syndicate offers $4.8M/yr in title sponsorship. Heritage purists warn it tarnishes country club dignity.",
      category = DecisionCategory.SPONSORSHIP,
      weekCreated = week,
      options = listOf(
        DecisionOption(
          id = "accept_syndicate", label = "Sign Regulated Betting Partner",
          summary = "Major cash windfall to fund purses, with a minor prestige dip.",
          treasuryDelta = 4_800_000L, approvalDelta = -3, moraleDelta = 2, rivalTourTemptationDelta = -4, prestigeDelta = -4,
          newsHeadline = "Gilded Tour inks lucrative regulated sportsbook partnership"
        ),
        DecisionOption(
          id = "decline_syndicate", label = "Decline for Luxury Watch Brand",
          summary = "Smaller check, massive heritage credibility boost.",
          treasuryDelta = 1_100_000L, approvalDelta = 5, moraleDelta = 1, rivalTourTemptationDelta = 0, prestigeDelta = 5,
          newsHeadline = "Commission rejects sportsbook cash to safeguard luxury brand"
        )
      )
    ),
    CommissionerDecision(
      id = "crisis_docuseries",
      title = "All-Access Locker Room Docuseries",
      description = "A flagship streaming platform offers $2.8M to embed cameras inside both Golf range sessions and Tennis players' lounges.",
      category = DecisionCategory.BROADCAST,
      weekCreated = week,
      options = listOf(
        DecisionOption(
          id = "greenlight_doc", label = "Greenlight Full Access ($2.8M)",
          summary = "Drives massive global star power and fresh sponsor interest.",
          treasuryDelta = 2_800_000L, approvalDelta = 4, moraleDelta = -2, rivalTourTemptationDelta = -5, prestigeDelta = 5,
          newsHeadline = "Streaming docuseries takes fans inside Gilded Tour clubhouses"
        ),
        DecisionOption(
          id = "protect_sanctuary", label = "Keep Player Sanctuaries Private",
          summary = "Boosts locker-room trust and focus during championship stretches.",
          treasuryDelta = 0L, approvalDelta = 1, moraleDelta = 6, rivalTourTemptationDelta = -2, prestigeDelta = 1,
          newsHeadline = "Commission keeps tour clubhouses strictly off-limits to cameras"
        )
      )
    ),
    CommissionerDecision(
      id = "crisis_wildcard_dispute",
      title = "Major Wildcard Selection Controversy",
      description = "Sponsors lobby fiercely to hand a Grand Slam wildcard to a viral celebrity draw instead of the highest-ranked qualifier.",
      category = DecisionCategory.INTEGRITY,
      weekCreated = week,
      options = listOf(
        DecisionOption(
          id = "merit_qualifier", label = "Award Spot on Pure Ranking Merit",
          summary = "Wins respect from veterans and purists alike.",
          treasuryDelta = 0L, approvalDelta = 5, moraleDelta = 5, rivalTourTemptationDelta = -4, prestigeDelta = 4,
          newsHeadline = "Tour chooses merit-based qualifier over headline wildcard pick"
        ),
        DecisionOption(
          id = "commercial_pick", label = "Grant Sponsor's Box-Office Pick",
          summary = "Spikes gate revenue and clicks while irking ranking grinders.",
          treasuryDelta = 1_650_000L, approvalDelta = -2, moraleDelta = -5, rivalTourTemptationDelta = 5, prestigeDelta = -2,
          newsHeadline = "Box-office wildcard lights up ticket sales amid locker grumbling"
        )
      )
    ),
    CommissionerDecision(
      id = "crisis_blackout",
      title = "Regional Cable Blackout Dispute",
      description = "A carriage fee stalemate pulled Saturday coverage off 12 million homes right before a Signature 1000 weekend.",
      category = DecisionCategory.BROADCAST,
      weekCreated = week,
      options = listOf(
        DecisionOption(
          id = "free_stream", label = "Open Free Direct-to-Fan Stream",
          summary = "Immediate PR triumph and surging approval, short-term revenue hit.",
          treasuryDelta = -950_000L, approvalDelta = 8, moraleDelta = 4, rivalTourTemptationDelta = -4, prestigeDelta = 3,
          newsHeadline = "Emergency free livestream defeats cable blackout on championship weekend"
        ),
        DecisionOption(
          id = "hold_carriage", label = "Demand Full Carriage Fee",
          summary = "Collects contract penalties while frustrated fans miss live action.",
          treasuryDelta = 1_100_000L, approvalDelta = -6, moraleDelta = -3, rivalTourTemptationDelta = 4, prestigeDelta = -2,
          newsHeadline = "Viewers frustrated as regional blackout drags through Sunday finish"
        )
      )
    ),
    CommissionerDecision(
      id = "crisis_legend_farewell",
      title = "Iconic Legend Requests Farewell Pass",
      description = "A beloved 9-time Major winner nearing retirement asks for a special exemption straight into the season-ending Finals field.",
      category = DecisionCategory.PLAYER_RELATIONS,
      weekCreated = week,
      options = listOf(
        DecisionOption(
          id = "honor_legend", label = "Grant Honorary Farewell Exemption",
          summary = "Unforgettable television send-off and surging global ratings.",
          treasuryDelta = 1_900_000L, approvalDelta = 6, moraleDelta = 5, rivalTourTemptationDelta = -4, prestigeDelta = 5,
          newsHeadline = "Emotional farewell exemption sends ratings soaring for tour icon"
        ),
        DecisionOption(
          id = "strict_qual", label = "Keep Finals Strictly Top-Ranked",
          summary = "Protects competitive purity for rising contenders.",
          treasuryDelta = 0L, approvalDelta = 1, moraleDelta = -3, rivalTourTemptationDelta = 2, prestigeDelta = 2,
          newsHeadline = "Commission declines honorary Finals bid, upholding strict qualification"
        )
      )
    )
  )

  fun decisionPoolWithThreeRulings(week: Int): List<CommissionerDecision> = decisionPool(week).map { dec ->
    if (dec.options.size >= 3) dec else {
      val third = when (dec.category) {
        DecisionCategory.RIVAL_TOUR -> DecisionOption(
          id = "${dec.id}_summit",
          label = "Convene Star Advisory Summit ($1.2M)",
          summary = "Brings marquee captains to the table with performance bonuses instead of flat cash.",
          treasuryDelta = -1_200_000L, approvalDelta = 4, moraleDelta = 5, rivalTourTemptationDelta = -10, prestigeDelta = 2,
          newsHeadline = "Advisory summit charts measured path forward after ${dec.title.lowercase()}"
        )
        DecisionCategory.INTEGRITY -> DecisionOption(
          id = "${dec.id}_committee",
          label = "Form Blue-Ribbon Rules Committee ($450K)",
          summary = "Buys time for transparent rulebook reform with balanced stakeholder buy-in.",
          treasuryDelta = -450_000L, approvalDelta = 3, moraleDelta = 1, rivalTourTemptationDelta = -2, prestigeDelta = 3,
          newsHeadline = "Blue-ribbon panel appointed to review ${dec.title.lowercase()}"
        )
        DecisionCategory.BROADCAST -> DecisionOption(
          id = "${dec.id}_hybrid",
          label = "Split Window w/ Digital Companion Feed",
          summary = "Offsets disruption with a sleek streaming overlay and sponsor reads.",
          treasuryDelta = 650_000L, approvalDelta = 3, moraleDelta = 1, rivalTourTemptationDelta = -1, prestigeDelta = 2,
          newsHeadline = "Hybrid broadcast fix steadies viewership during ${dec.title.lowercase()}"
        )
        DecisionCategory.VENUE_OPS -> DecisionOption(
          id = "${dec.id}_phased",
          label = "Deploy Phased Operations Reserve ($500K)",
          summary = "Stabilizes conditions cleanly without straining capital reserves.",
          treasuryDelta = -500_000L, approvalDelta = 3, moraleDelta = 2, rivalTourTemptationDelta = -1, prestigeDelta = 2,
          newsHeadline = "Steady operations response keeps venue running smoothly"
        )
        DecisionCategory.SPONSORSHIP -> DecisionOption(
          id = "${dec.id}_pilot",
          label = "Approve One-Season Regional Pilot ($2.1M)",
          summary = "Captures upside selectively while keeping heritage partners comfortable.",
          treasuryDelta = 2_100_000L, approvalDelta = 2, moraleDelta = 2, rivalTourTemptationDelta = -2, prestigeDelta = 1,
          newsHeadline = "Tour tests limited commercial pilot following sponsor debate"
        )
        DecisionCategory.PLAYER_RELATIONS -> DecisionOption(
          id = "${dec.id}_mediation",
          label = "Enter Joint Player-Board Mediation ($600K)",
          summary = "Lowers temperature quickly with targeted locker-room concessions.",
          treasuryDelta = -600_000L, approvalDelta = 3, moraleDelta = 5, rivalTourTemptationDelta = -6, prestigeDelta = 2,
          newsHeadline = "Joint mediation resolves friction after ${dec.title.lowercase()}"
        )
      }
      dec.copy(options = dec.options + third)
    }
  }
}
