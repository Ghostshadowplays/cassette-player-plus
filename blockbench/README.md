# Editing the models

Open a project in Blockbench 5. Each project includes the textures and links them to the PNGs under `src/main/resources/assets/cassette_player_plus/textures`. All textures use a 128 × 128 pixel grid. To preview a different tape or player, select all cubes and apply the desired texture to all faces.

| Project | Geometry under `assets/cassette_player_plus/models` |
| --- | --- |
| [Boombox](boombox.bbmodel) | `block/boombox.json` |
| [Tape duplicator](tape_duplicator.bbmodel) | `block/tape_duplicator.json` |
| [Headphones](headphones.bbmodel) | `item/headphones.json` |
| [Portable player](cassette_player.bbmodel) | `item/player_shell.json` |
| [Tapes](cassette.bbmodel) | `item/tape_shell.json` |
| [Case](cassette_case.bbmodel) | `item/cassette_case.json` |

Export a Java block/item model with the default texture selected. When updating a shared shell, copy the elements and display settings into the geometry file and keep the face references as `#skin`. The child models select the texture and handle the retro and colour overrides. The four modern tape indices run from purple through green and blue to red.

Save texture edits to the linked PNGs. For modern items with a matching PNG under `assets/music/textures/item`, update that copy too. If you change the boombox outline, update `SHAPE_NORTH` in `BoomboxBlock.java` under `src/main` and `versions/1.21.11/src/main`. The game rotates the shape for the other three directions.

The cable is drawn in game so it follows the head and hand. If you move the headphone socket or player jack, adjust the attachment points in `HeadphoneCable.java`. For changes to the player's first-person or third-person display transforms, also update `Headphones.connect` under `versions/1.21.11`.

For the boombox, the third-person hand display settings control the handle grip. The offhand shoulder pose uses the model's untransformed geometry and `BoomboxShoulder.position` in player coordinates. If the base of the model changes, adjust its height there.
