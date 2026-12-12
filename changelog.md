# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.1.0] - 2026-12-10
### Added:
- Sky Raiders would consume fuel from boilers if provided, even if they already can pilot Immersive Aircraft helicopters/planes 
without fuel. 

### Fixed:
- Fixed sky raider pilots using their own weapons while flying, such as crossbows or modded guns (Pillager Guns).

### Changed:
- Improved sky raiders' performance: lighter target checks and fewer entity searches.
- Overhauled sky raiders AI targeting logic and firing logic, making them much more aggressive:
1. Sky raiders would shoot at either their attacker or at the closet potential target,
with the attacker having the higher priority.
2. Sky raiders would also start following entities that has got a hit on them, which would cause them prioritize 
to attack them.
- Overhauled sky raiders' shooting algorithm:
1. Rotary Cannons now fire from a magazine instead of fixed bursts: By default, Gyrodyne 8, Biplane 12, Bamboo
Hopper 16 bullets, configurable per type. Empty cannons reload (40 ticks by default, configurable). 
2. Sky raiders would reload while no target is in fire range, faster the fewer bullets are missing, and can cut a reload 
short once it is half done when a target comes in sight.

## [1.0.2] - 2026-12-09
### Fixed:
- Fixed sky raiders' Rotary Cannon bullets and Bomb Bay bombs starting away from the vehicle, by using drawing 
prediction. Raiders would now aim and fire from where the vehicle is actually displayed in world.

## [1.0.1] - 2026-12-09
### Fixed:
- Fixed Rotary Cannon not rotating when sky raiders aim or shoot.
