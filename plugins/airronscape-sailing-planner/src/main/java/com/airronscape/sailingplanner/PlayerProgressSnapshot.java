package com.airronscape.sailingplanner;

import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.runelite.api.Client;
import net.runelite.api.Experience;
import net.runelite.api.GameState;
import net.runelite.api.Quest;
import net.runelite.api.QuestState;
import net.runelite.api.Skill;

/**
 * Immutable client-thread snapshot of live player levels, XP, and Sailing quest states.
 */
public final class PlayerProgressSnapshot
{
	private static final Set<Skill> TRACKED_SKILLS = collectTrackedSkills();
	private static final Set<Quest> TRACKED_QUESTS = collectTrackedQuests();

	private final boolean loggedIn;
	private final Map<Skill, Integer> levels;
	private final Map<Skill, Integer> xp;
	private final Map<Quest, QuestState> questStates;

	private PlayerProgressSnapshot(
		boolean loggedIn,
		Map<Skill, Integer> levels,
		Map<Skill, Integer> xp,
		Map<Quest, QuestState> questStates)
	{
		this.loggedIn = loggedIn;
		this.levels = Collections.unmodifiableMap(levels);
		this.xp = Collections.unmodifiableMap(xp);
		this.questStates = Collections.unmodifiableMap(questStates);
	}

	public static PlayerProgressSnapshot loggedOut()
	{
		return new PlayerProgressSnapshot(
			false,
			Collections.emptyMap(),
			Collections.emptyMap(),
			Collections.emptyMap()
		);
	}

	/**
	 * Must be called on the RuneLite client thread.
	 */
	public static PlayerProgressSnapshot capture(Client client)
	{
		if (client == null || client.getGameState() != GameState.LOGGED_IN)
		{
			return loggedOut();
		}

		Map<Skill, Integer> levels = new EnumMap<>(Skill.class);
		Map<Skill, Integer> xp = new EnumMap<>(Skill.class);
		for (Skill skill : TRACKED_SKILLS)
		{
			try
			{
				levels.put(skill, Math.max(1, client.getRealSkillLevel(skill)));
				xp.put(skill, Math.max(0, client.getSkillExperience(skill)));
			}
			catch (Exception ignored)
			{
				levels.put(skill, 1);
				xp.put(skill, 0);
			}
		}

		Map<Quest, QuestState> states = new EnumMap<>(Quest.class);
		for (Quest quest : TRACKED_QUESTS)
		{
			try
			{
				QuestState st = quest.getState(client);
				states.put(quest, st != null ? st : QuestState.NOT_STARTED);
			}
			catch (Exception ignored)
			{
				states.put(quest, QuestState.NOT_STARTED);
			}
		}

		return new PlayerProgressSnapshot(true, levels, xp, states);
	}

	private static Set<Skill> collectTrackedSkills()
	{
		Set<Skill> set = new LinkedHashSet<>();
		set.add(Skill.SAILING);
		for (SailingQuestData.QuestSpec spec : SailingQuestData.SAILING_QUESTS)
		{
			set.addAll(spec.getSkillRequirements().keySet());
		}
		return Collections.unmodifiableSet(set);
	}

	private static Set<Quest> collectTrackedQuests()
	{
		Set<Quest> set = new LinkedHashSet<>();
		for (SailingQuestData.QuestSpec spec : SailingQuestData.SAILING_QUESTS)
		{
			set.add(spec.getQuest());
			set.addAll(spec.getQuestPrerequisites());
		}
		return Collections.unmodifiableSet(set);
	}

	public boolean isLoggedIn()
	{
		return loggedIn;
	}

	public int getLevel(Skill skill)
	{
		return levels.getOrDefault(skill, 1);
	}

	public int getXp(Skill skill)
	{
		return xp.getOrDefault(skill, 0);
	}

	public QuestState getQuestState(Quest quest)
	{
		return questStates.getOrDefault(quest, QuestState.NOT_STARTED);
	}

	public boolean isQuestFinished(Quest quest)
	{
		return getQuestState(quest) == QuestState.FINISHED;
	}

	public int getXpRemaining(Skill skill, int targetLevel)
	{
		if (getLevel(skill) >= targetLevel)
		{
			return 0;
		}
		int targetXp = Experience.getXpForLevel(Math.min(99, Math.max(1, targetLevel)));
		return Math.max(0, targetXp - getXp(skill));
	}

	public int countMissingRequirements(SailingQuestData.QuestSpec spec)
	{
		int missing = 0;
		for (Map.Entry<Skill, Integer> entry : spec.getSkillRequirements().entrySet())
		{
			if (getLevel(entry.getKey()) < entry.getValue())
			{
				missing++;
			}
		}
		for (Quest prereq : spec.getQuestPrerequisites())
		{
			if (!isQuestFinished(prereq))
			{
				missing++;
			}
		}
		return missing;
	}

	@Override
	public boolean equals(Object o)
	{
		if (this == o)
		{
			return true;
		}
		if (!(o instanceof PlayerProgressSnapshot))
		{
			return false;
		}
		PlayerProgressSnapshot that = (PlayerProgressSnapshot) o;
		return loggedIn == that.loggedIn
			&& Objects.equals(levels, that.levels)
			&& Objects.equals(xp, that.xp)
			&& Objects.equals(questStates, that.questStates);
	}

	@Override
	public int hashCode()
	{
		return Objects.hash(loggedIn, levels, xp, questStates);
	}
}
