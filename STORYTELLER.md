# Storyteller guide

How to run a game of Trouble Brewing with the plugin, from setup to the end. You are the Storyteller: you don't
get a seat, you run the game. Everyone in the game sees their role, the day and how many are alive in the sidebar,
and their sky turns to midnight at night and noon during the day.

## 1. Setup

| Step | Command | What happens |
|------|---------|--------------|
| Create the game | `/botc create` | You become the Storyteller. Needs `botc.command.create`; every Storyteller command (start, stop, night, day, kill, …) also needs `botc.command.storyteller`. |
| Players join | `/botc join` (players), or `/botc joinall` (Storyteller) to add everyone online | 5–15 players. `/botc leave` takes them out while still in the lobby. |
| Start | `/botc start` | Roles are dealt at random but nobody is told yet. Change any of them with `/botc setrole` and check them with `/botc grimoire`. |
| Begin | `/botc begin` | Night 1 begins. Each player is told their role and gets a role book and a seat book; you get the seat book. Needs exactly one Demon; you're warned if the role counts differ from the official setup. |

On begin you get the **wake order** for Night 1. With 7 or more players the evil team is told automatically:
Minions learn who the Demon is, the Demon learns the Minions and gets 3 bluffs in chat and as a Bluffs book (you are told the bluffs too).
With fewer than 7 there is no evil info, as in the rules.

The Drunk is told a Townsfolk role that isn't in play. They wake as that role; give them false information.

## 2. Night

1. `/botc order` shows who to wake, in order. Dead players are left out, except the Ravenkeeper.
2. Go down the list. For each role:
   - Give information privately: `/botc tell <player> <message>`, e.g. `/botc tell Alice One of Bob and Carol is the Chef`.
   - Mark what happened with reminder tokens: `/botc remind <player> <token>`. Running it again removes the token.
     Tokens: `POISONED`, `PROTECTED`, `RED_HERRING`, `BUTLER_MASTER`, `ABILITY_USED`.
   - Carry out the Imp's kill: `/botc kill <player>`. Check the Monk (`PROTECTED`) and the Soldier yourself first;
     if they're safe, just don't run the kill.
3. `/botc grimoire` shows every seat with its real role, what the Drunk thinks they are, dead/ghost vote, and tokens.

`POISONED` and `PROTECTED` are cleared automatically when the next night starts, so put them on again each night.

Night deaths are kept secret: nobody is told, and the sidebar's alive count doesn't drop until dawn.

## 3. Day

1. `/botc day` announces who died in the night.
2. Players discuss. When someone nominates: `/botc nominate <nominator> <nominee>`.
   - Each player may nominate once and be nominated once per day. Dead players can't nominate.
   - A dialog opens with a checkbox for every player who can vote. Tick everyone who raised their hand, then
     **Count votes**. Everyone is told the result and who is on the block.
   - Dead players who vote spend their ghost vote automatically; dead players without one aren't listed.
   - **Cancel** (or Esc) throws the vote away, but the nomination still counts as used.
3. Repeat for more nominations. A player goes on the block with at least half the living players' votes
   (rounded up) and more votes than anyone else today. A tie means nobody is on the block.
4. `/botc execute` executes whoever is on the block (or announces that nobody was). This ends voting for the day:
   it works once per day, and no nominations or votes are allowed after it.
5. `/botc night` starts the next night. Go back to step 2.

## 4. The game ends by itself

- **Good wins** when no Demon is alive.
- **Evil wins** when only 2 players are alive, or when the Saint is executed (unless the Saint is `POISONED`).

Everyone is told who won. Start the next game with `/botc create`. `/botc stop` ends a game early.

## Handled for you

- **Scarlet Woman**: becomes the Imp when the Demon dies with 5 or more players alive (unless `POISONED`).
- **Saint** execution and ghost votes, as above.
- Any role change is told to the player and updates their sidebar.

## You handle these by hand

- **Imp killing itself (star pass)**: run `/botc setrole <minion> IMP` *first*, then `/botc kill <imp>`.
  The other way round, the game sees no Demon and good wins on the spot.
- **Slayer**: if the shot hits the Demon, `/botc kill <demon>`; mark the Slayer with `ABILITY_USED` either way.
- **Virgin**: if a Townsfolk nominates the Virgin, `/botc kill <nominator>` and skip the vote. Mark `ABILITY_USED`.
- **Mayor**: there's no command to declare a winner yet, so the Mayor's win with 3 players alive and no
  execution can't be recorded. Announce it and `/botc stop`.
- **Recluse, Spy, Drunk, poisoned players**: false or misleading info is up to you in `/botc tell`.
- **Ravenkeeper, Undertaker, Empath, Fortune Teller…**: all information goes through `/botc tell`.

## Other commands

| Command | Who | What |
|---------|-----|------|
| `/botc role` | players | Shows your role again. |
| `/botc setrole <player> <role> [believes]` | Storyteller | Changes a role; the player is told. A Drunk gets `[believes]` as their fake Townsfolk, or a random one not in play. |
| `/botc book roles` | anyone | Opens the book of every role and its ability. Add `give` to get it as an item. |
| `/botc book seats` | anyone in a game | Opens the seat numbers, with the dead crossed out. Add `give` to get it as an item. |
| `/botc reload` | admin | Reloads `config.yml` (prefix, custom role names). |
| `/botc debug vote [players]` | admin | Test game with fake players at Day 1, opens a vote. Replaces any running game. |
| `/botc debug nominate <seat> <seat>` | admin | Nominates by seat number, for fake players. |

## Testing with bots

1. Set `online-mode=false` in `run/server.properties` (test server only), then `./gradlew runServer`.
2. `/botc create`, then `cd bots && node bots.js 7`. Bot1–Bot7 join; what they see is printed in the terminal.
3. Run the game as above, using the bots' names.
