package com.pureprotection.data;

import net.runelite.api.Skill;
import org.junit.Test;

import java.util.Optional;

import static org.junit.Assert.*;

public class QuestDatabaseTest
{
    @Test
    public void loadsQuestsJsonAndContainsHolyGrail()
    {
        QuestDatabase db = new QuestDatabase();
        assertNotNull("QuestDatabase should instantiate", db);
        assertNotNull("Quests list should not be null", db.getQuests());
        assertFalse("Quests list should not be empty", db.getQuests().isEmpty());

        Optional<QuestDatabase.Record> holy = db.getQuests().stream()
            .filter(r -> "holy_grail".equalsIgnoreCase(r.getId()) ||
                         (r.getName() != null && r.getName().equalsIgnoreCase("Holy Grail")))
            .findFirst();

        assertTrue("Holy Grail quest should be present in database", holy.isPresent());
        QuestDatabase.Record rec = holy.get();
        assertNotNull("Risk skills should be present for Holy Grail", rec.getRiskSkills());
        assertTrue("Holy Grail should list DEFENCE as risky",
            rec.getRiskSkills().stream().anyMatch(s -> s == Skill.DEFENCE));
        assertTrue("Holy Grail should list PRAYER as risky",
            rec.getRiskSkills().stream().anyMatch(s -> s == Skill.PRAYER));
    }
}


