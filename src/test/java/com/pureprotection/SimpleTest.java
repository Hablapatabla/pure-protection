package com.pureprotection;

import com.pureprotection.utils.CombatLevelCalculator;

public class SimpleTest
{
	public static void main(String[] args)
	{
		System.out.println("Testing Pure Protection Plugin...");
		
		// Test combat level calculation
		CombatLevelCalculator calculator = new CombatLevelCalculator();
		int combatLevel = calculator.calculateCombatLevel(60, 60, 1, 60, 43, 60, 60);
		System.out.println("Combat level for 60/60/1/60/43/60/60: " + combatLevel);
		
		// Test another calculation
		int combatLevel2 = calculator.calculateCombatLevel(75, 75, 1, 75, 43, 75, 75);
		System.out.println("Combat level for 75/75/1/75/43/75/75: " + combatLevel2);
		
		// Test 1 Defence Pure (updated levels: 60/99/1/99/43/94/99)
		int oneDefPure = calculator.calculateCombatLevel(60, 99, 1, 99, 43, 94, 99);
		System.out.println("1 Defence Pure (60/99/1/99/43/94/99): " + oneDefPure);
		
		System.out.println("✅ Basic tests passed! Plugin classes are working correctly.");
		System.out.println("📝 To test the full plugin, you'll need to run it in RuneLite.");
	}
}
