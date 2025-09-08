package com.pureprotection.data;

import lombok.Builder;
import lombok.Value;
import net.runelite.api.Skill;

import java.util.EnumMap;
import java.util.Map;

/**
 * Minimal placeholder for quest reward data. Replace with real dataset.
 */
@Value
@Builder
public class QuestEffects
{
    String questName;
    /** XP rewards by skill (flat award). */
    @Builder.Default
    Map<Skill, Integer> xpBySkill = new EnumMap<>(Skill.class);
    /** True if quest has lamp choice affecting listed skills. */
    @Builder.Default
    Map<Skill, Boolean> lampChoices = new EnumMap<>(Skill.class);
}


