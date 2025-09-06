# Pure Protection Plugin

A comprehensive protection system for Old School RuneScape pure accounts that prevents actions that could compromise desired combat levels, skill levels, or account builds.

## Features

### Phase 1 - Core Protection System ✅

- **Level Monitoring**: Real-time tracking of all skill levels and combat level
- **Combat Level Calculation**: Accurate OSRS combat level calculation
- **Protection Modes**: 
  - Strict Mode: Blocks all risky actions
  - Warning Mode: Shows warnings for risky actions
  - Disabled Mode: No protection
- **Visual Overlay**: Shows current levels, targets, and protection status
- **Configuration**: Comprehensive settings for target levels and protection options

### Planned Features

- **Phase 2**: Combat Protection (attack styles, equipment restrictions)
- **Phase 3**: Quest Protection (block quest completion that affects levels)
- **Phase 4**: Advanced Features (XP tracking, profile management)
- **Phase 5**: Enhanced UI and polish

## Installation

1. Clone this repository
2. Install Java 11 or higher
3. Build the plugin: `./gradlew build`
4. Run the test: `./gradlew shadowJar`
5. The plugin will be available in RuneLite's external plugins

## Configuration

### Protection Settings
- **Protection Mode**: Choose between Strict, Warning, or Disabled
- **Combat Protection**: Enable/disable combat level protection
- **Quest Protection**: Enable/disable quest completion protection
- **Equipment Protection**: Enable/disable equipment change protection

### Target Levels
Set your desired levels for each combat skill:
- Attack Level
- Strength Level
- Defence Level
- Ranged Level
- Prayer Level
- Magic Level
- Combat Level

### UI Settings
- **Show Overlay**: Display protection status overlay
- **Show Warnings**: Display warning messages in chat
- **Show Combat Level**: Display current and target combat level

## How It Works

1. **Level Monitoring**: The plugin continuously monitors your skill levels and combat level
2. **Violation Detection**: When a level exceeds your target, the plugin detects the violation
3. **Action Response**: Based on your protection mode:
   - **Strict**: Blocks the action completely
   - **Warning**: Shows a warning message but allows the action
   - **Disabled**: No protection

## Combat Level Formula

The plugin uses the official OSRS combat level formula:
```
Combat Level = floor(0.25 * (defence + hitpoints + floor(prayer/2)) + 0.325 * highest_combat_style)
```

Where highest_combat_style is the maximum of:
- Melee: attack + strength
- Magic: magic + magic
- Ranged: ranged + ranged

## Development

### Project Structure
```
src/main/java/com/pureprotection/
├── PureProtectionPlugin.java          # Main plugin class
├── config/
│   └── PureProtectionConfig.java      # Configuration interface
├── protection/
│   ├── LevelMonitor.java              # Level monitoring
│   └── ActionBlocker.java             # Core blocking system
├── ui/
│   └── PureProtectionOverlay.java     # Visual indicators
└── utils/
    └── CombatLevelCalculator.java     # Combat level calculations
```

### Building
```bash
./gradlew build
```

### Testing
```bash
./gradlew shadowJar
```

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Test thoroughly
5. Submit a pull request

## License

This project is licensed under the BSD 2-Clause License - see the LICENSE file for details.

## Support

For issues, feature requests, or questions, please open an issue on GitHub.

## Disclaimer

This plugin is not affiliated with Jagex or RuneLite. Use at your own risk. Always follow Jagex's rules and terms of service.