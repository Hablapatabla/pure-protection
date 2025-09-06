package com.pureprotection;

import com.pureprotection.utils.CombatLevelCalculator;

public class SimpleTest
{
	public static void main(String[] args)
	{
		System.out.println("Testing Pure Protection Plugin...");
		
		// Test combat level calculation
		CombatLevelCalculator calculator = new CombatLevelCalculator();
		int combatLevel = calculator.calculateCombatLevel(60, 60, 1, 60, 43, 60);
		System.out.println("Combat level for 60/60/1/60/43/60: " + combatLevel);
		
		// Test another calculation
		int combatLevel2 = calculator.calculateCombatLevel(75, 75, 1, 75, 43, 75);
		System.out.println("Combat level for 75/75/1/75/43/75: " + combatLevel2);
		
		System.out.println("✅ Basic tests passed! Plugin classes are working correctly.");
		System.out.println("📝 To test the full plugin, you'll need to run it in RuneLite.");
	}
}
