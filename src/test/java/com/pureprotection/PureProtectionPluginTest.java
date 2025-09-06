package com.pureprotection;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class PureProtectionPluginTest
{
	public static void main(String[] args) throws Exception
	{
		// Load the plugin and start RuneLite
		ExternalPluginManager.loadBuiltin(com.pureprotection.PureProtectionPlugin.class);
		RuneLite.main(args);
	}
}
