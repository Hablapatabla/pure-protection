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

    @Test
    public void containsAttackXpQuests()
    {
        QuestDatabase db = new QuestDatabase();
        String[] ids = new String[] {
            "vampire_slayer",
            "waterfall_quest",
            "tree_gnome_village",
            "the_grand_tree",
            "fight_arena",
            "monkey_madness_i"
        };

        for (String id : ids)
        {
            Optional<QuestDatabase.Record> q = db.getQuests().stream()
                .filter(r -> id.equalsIgnoreCase(r.getId()))
                .findFirst();
            assertTrue("Expected quest id present: " + id, q.isPresent());
            assertTrue("Expected ATTACK risk for: " + id,
                q.get().getRiskSkills() != null && q.get().getRiskSkills().stream().anyMatch(s -> s == Skill.ATTACK));
        }
    }

    @Test
    public void containsDefenceXpQuests()
    {
        QuestDatabase db = new QuestDatabase();
        String[] ids = new String[] {
            "a_souls_bane",
            "in_search_of_the_myreque",
            "in_aid_of_the_myreque",
            "nature_spirit",
            "what_lies_below",
            "the_fremennik_trials",
            "heroes_quest",
            "between_a_rock",
            "olafs_quest",
            "holy_grail",
            "dragon_slayer_i",
            "knight_waves_training_grounds",
            "kings_ransom"
        };

        for (String id : ids)
        {
            Optional<QuestDatabase.Record> q = db.getQuests().stream()
                .filter(r -> id.equalsIgnoreCase(r.getId()))
                .findFirst();
            assertTrue("Expected quest id present: " + id, q.isPresent());
            assertTrue("Expected DEFENCE risk for: " + id,
                q.get().getRiskSkills() != null && q.get().getRiskSkills().stream().anyMatch(s -> s == Skill.DEFENCE));
        }
    }
}


