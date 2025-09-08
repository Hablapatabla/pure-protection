package com.pureprotection.data;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Getter;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Skill;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.io.InputStream;
import java.util.*;
import com.google.inject.Singleton;

@Slf4j
@Singleton
public class QuestDatabase
{
    @Getter
    private final List<Record> quests;

    private final Map<String, Record> nameIndex;

    public QuestDatabase()
    {
        this.quests = load();
        if (quests.isEmpty())
        {
            log.error("QuestDatabase loaded 0 quests; risk detection will be degraded");
        }
        this.nameIndex = new HashMap<>();
        for (Record r : quests)
        {
            nameIndex.put(r.name.toLowerCase(Locale.ROOT), r);
            for (String kw : r.keywords)
            {
                nameIndex.put(kw.toLowerCase(Locale.ROOT), r);
            }
        }
    }

    public Optional<Record> matchByText(String text)
    {
        if (text == null || text.isEmpty())
        {
            return Optional.empty();
        }
        String t = text.toLowerCase(Locale.ROOT);
        for (Record r : quests)
        {
            if (t.contains(r.name.toLowerCase(Locale.ROOT)))
            {
                return Optional.of(r);
            }
            for (String kw : r.keywords)
            {
                if (t.contains(kw.toLowerCase(Locale.ROOT)))
                {
                    return Optional.of(r);
                }
            }
        }
        return Optional.empty();
    }

    private static List<Record> load()
    {
        try (InputStream in = QuestDatabase.class.getResourceAsStream("/com/pureprotection/data/quests.json"))
        {
            ObjectMapper mapper = new ObjectMapper();
            return mapper.readValue(in, new TypeReference<List<Record>>(){});
        }
        catch (Exception e)
        {
            log.error("Failed to load quests.json", e);
            return Collections.emptyList();
        }
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Record
    {
        private String id;
        private String name;
        private List<String> keywords;
        private List<Skill> riskSkills;
        private List<String> gatingNpcs;
    }
}


