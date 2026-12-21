# HelpGen documentation

**HelpGen 1.0.0** · Overview

Start in game with `/tutorial docs` or follow this written course. Build a Minecraft tutorial that players can finish by doing the work themselves. In **Harbor Walk**, a floating sign welcomes the player, a spectator camera reveals the pier and an NPC leads the way to a workshop. The lesson waits for real actions before it pays out.

[Start the course →](learn/01-install.md) · [راهنمای فارسی](fa/start.md) · [Java API](develop/01-setup.md)

## Choose your starting point

| I want to… | Go to |
| --- | --- |
| Try a lesson in the game | [Play with /tutorial](learn/02-player.md) |
| Write a working YAML lesson | [Create a draft](learn/03-first-lesson.md) |
| Require a command, a chest or an anvil | [Ordered tasks](reference/tasks.md) |
| Find a command or permission | [Players](reference/player.md) · [Admins](reference/commands.md) · [Authors](reference/authoring.md) |
| Find a setting or its default | [Files](reference/settings.md) · [Lessons](reference/lesson.md) · [Stages](reference/stage.md) |
| Fix a problem on a running server | [Troubleshooting](operations/troubleshooting.md) |

## Learn by building

Use a test world with a chest, an anvil and room to walk. Follow chapters 1–11 with a single draft named `harbor_walk`. Chapter 12 includes a second, self-contained lesson for testing your work.

| Chapter | What you will do |
| --- | --- |
| [01 · Install](learn/01-install.md) | Build or install version 1.0.0 and check startup. |
| [02 · Play](learn/02-player.md) | Try the handbook and inspect your progress. |
| [03 · First draft](learn/03-first-lesson.md) | Save a private lesson and preview it. |
| [04 · Timeline](learn/04-stages.md) | Order six stops and time each caption. |
| [05 · View](learn/05-view.md) | Position floating text in front of the player. |
| [06 · Spect](learn/06-spect.md) | Capture a shot and control camera movement. |
| [07 · NPC](learn/07-npc.md) | Place a guide, record a route and require a click. |
| [08 · Tasks](learn/08-tasks.md) | Check commands, menus and specific containers in order. |
| [09 · Decisions](learn/09-branching.md) | Ask a question and route each answer. |
| [10 · Rewards](learn/10-rewards.md) | Grant a first-completion reward. |
| [11 · Publication](learn/11-publish.md) | Validate, release and recover a lesson. |
| [12 · Final project](learn/12-capstone.md) | Import the complete harbor tour and run acceptance checks. |

## Look up a value

- **Authoring** · [Player commands](reference/player.md) · [Admin commands](reference/commands.md) · [Mode commands](reference/authoring.md)
- **Behavior** · [Tasks](reference/tasks.md) · [Actions and conditions](reference/actions.md) · [Reward delivery](reference/rewards.md)
- **YAML** · [Configuration map](reference/settings.md) · [Lesson defaults](reference/lesson.md) · [Stage fields and curves](reference/stage.md) · [Storage](reference/storage.md)
- **Interface** · [Menus](reference/menus.md) · [Languages](reference/language.md) · [543 English strings](reference/translations.md)
- **Examples** · [Lesson library and 59-chapter operator course](reference/examples.md)

## Run a server

See [optional plugins and the web editor](operations/integrations.md), [troubleshooting](operations/troubleshooting.md), the [100-feature inventory](operations/features.md) and [verification scope](operations/verification.md).

## Develop with Java

1. [Connect a Spigot plugin](develop/01-setup.md)
2. [Create and validate a catalog entry](develop/02-catalog.md)
3. [Drive playback from events](develop/03-playback.md)
4. [Register handlers and extensions](develop/04-events.md)
5. [Run the portable engine](develop/05-platforms.md)
6. [Look up public interfaces and types](develop/06-reference.md)

## Practice inside Minecraft

Use `/tutorial use` to learn the player controls. Administrators can run `/tutorial use view`, `/tutorial use spect` or `/tutorial use npc`. Follow the on-screen prompt, including closing menus when asked. Use `/tutorial stop` to leave a session.

---

[← Previous · راهنمای شروع HelpGen 1.0.0](fa/start.md) · [Contents](index.md) · [Next · Install HelpGen 1.0.0 →](learn/01-install.md)
