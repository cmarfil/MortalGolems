# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-07-05

### Added
- **Fall damage** for Iron Golems via data tag override (`fall_damage_immune`)
- **Drowning** — Iron Golems now lose air underwater (mixin on `decreaseAirSupply`)
- **Aging degradation** — configurable HP loss per in-game day (default: 4 HP/day)
- **Catch-up logic** — accumulated damage applied when chunks reload (max 5 days)
- **Iron block particles** — visual effect when degradation ticks
- **JSON configuration** — `config/mortal_golems.json` with hot-reload support
- **Command `/mortalgolems`** — shows mod status and active config
- **Command `/mortalgolems scan`** — scans nearby golems (50 block radius)
- **Command `/mortalgolems reload`** — reloads config without server restart
- **NBT persistence** — golem aging state survives server restarts
