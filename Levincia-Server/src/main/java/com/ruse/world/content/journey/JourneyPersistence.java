package com.ruse.world.content.journey;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Versioned decode with fail-closed handling of missing or invalid state. */
public final class JourneyPersistence {
    private JourneyPersistence() {}

    public static JourneyProgress load(JsonElement element, Gson gson) {
        try {
            JsonObject object = element.getAsJsonObject();
            // A partially stored record must fail closed instead of granting rewards twice.
            for (String name : new String[]{"version","suspended","day","week","dailyKills","weeklyKills",
                    "loginDays","streak","bestStreak","weeklyAwarded","attendanceAwarded","weeklyBosses",
                    "lifetimeKills","renown","pendingTickets","highestBossLogs","highestAchievements"}) {
                if (!object.has(name) || object.get(name).isJsonNull()) throw new IllegalArgumentException(name);
            }
            JourneyProgress result = gson.fromJson(object, JourneyProgress.class);
            if (!result.valid()) throw new IllegalArgumentException("invalid journey counters");
            return result;
        } catch (RuntimeException ex) {
            JourneyProgress disabled = new JourneyProgress();
            disabled.suspend();
            return disabled;
        }
    }

}
