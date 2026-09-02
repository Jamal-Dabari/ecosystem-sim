package dev.jamal.ecosystem.ecosystemsimulation.game.demo;

import com.jme3.anim.AnimComposer;
import com.jme3.app.Application;
import com.jme3.app.SimpleApplication;
import com.jme3.app.state.BaseAppState;
import com.jme3.asset.AssetLoader;
import com.jme3.asset.AssetManager;
import com.jme3.bounding.BoundingBox;
import com.jme3.bounding.BoundingVolume;
import com.jme3.collision.CollisionResult;
import com.jme3.collision.CollisionResults;
import com.jme3.font.BitmapFont;
import com.jme3.font.BitmapText;
import com.jme3.input.InputManager;
import com.jme3.input.KeyInput;
import com.jme3.input.controls.ActionListener;
import com.jme3.input.controls.KeyTrigger;
import com.jme3.light.AmbientLight;
import com.jme3.light.DirectionalLight;
import com.jme3.material.Material;
import com.jme3.math.ColorRGBA;
import com.jme3.math.FastMath;
import com.jme3.math.Quaternion;
import com.jme3.math.Ray;
import com.jme3.math.Vector3f;
import com.jme3.post.FilterPostProcessor;
import com.jme3.post.filters.FogFilter;
import com.jme3.renderer.Camera;
import com.jme3.renderer.ViewPort;
import com.jme3.scene.Geometry;
import com.jme3.scene.Node;
import com.jme3.scene.Spatial;
import com.jme3.scene.shape.Box;
import com.jme3.scene.shape.Sphere;
import com.jme3.terrain.geomipmap.TerrainQuad;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;


/**
 * Isolated test: a walk-around, first-person open world — endless procedural
 * terrain streamed in chunks around the player, scattered trees, slope-aware
 * traversal, and a little fog for depth. A completely separate "area" from the
 * Earth globe — pressing <b>F</b> swaps into it (the globe scene is hidden and
 * fully restored on the way out), so the two never mix.
 *
 * Drop-in:  stateManager.attach(new FirstPersonWorldDemo());
 * Rip-out:  delete that line and this file. Touches nothing else.
 *
 * Controls (while inside the world):
 *   W / A / S / D  move        Mouse  look
 *   Space          jump        Shift  sprint
 *   F              exit back to the Earth sim
 *
 * How the isolation works: on enter we detach every current root child (globe,
 * moon, satellite, ...), stash the references, and attach only this demo's own
 * world node + lights + sky colour + fog + a ground-clamped first-person
 * camera. On exit we detach ours and re-attach exactly what we stashed,
 * restoring the camera, fly-cam, background and post-processing to how we found
 * them. No references to any other state are needed, which is what keeps it a
 * clean one-line drop-in.
 *
 * Assets used are all built into jME (Lighting.j3md, Default.fnt) — no textures
 * to ship.
 *
 * <h2>Roadmap — path from this prototype to a real open world</h2>
 * Build in this order; each phase de-risks the next. This demo now implements a
 * thin vertical slice of phases&nbsp;1–4 so the pipeline is exercised end to
 * end; the notes below say what "done properly" looks like.
 * <ol>
 *   <li><b>Chunked terrain + streaming system (foundation, do first).</b>
 *       <i>Implemented here:</i> the world is a grid of {@link TerrainQuad}
 *       chunks loaded/unloaded around the player from a shared height function
 *       ({@link #heightAt}), so it is effectively endless and the player never
 *       depends on load order. <i>To harden:</i> async chunk generation off the
 *       render thread, LOD rings, and stitched edge normals (chunks currently
 *       compute normals independently, so lighting can seam faintly at borders).</li>
 *   <li><b>Prototype the traversal / balance mechanic on a small hand-built
 *       test terrain.</b> <i>Implemented here:</i> slope-aware movement — steep
 *       ground slows you down (see the {@code speedFactor} in {@link #update}).
 *       Tune this before scaling; if traversal isn't fun on one slope it won't
 *       be fun across a continent.</li>
 *   <li><b>Layer in procedural generation once traversal feels good.</b>
 *       <i>Implemented here:</i> trees are scattered per chunk, deterministically
 *       from the chunk coordinate, so content appears as you stream. <i>Next:</i>
 *       biomes, height-driven materials, rocks/grass, points of interest.</li>
 *   <li><b>Add atmosphere / art direction last, once the performance budget is
 *       known.</b> <i>Implemented here:</i> only a cheap {@link FogFilter} tuned
 *       to hide chunk pop-in at the view edge. Cheap to tune, expensive to redo
 *       if the terrain pipeline shifts — so it stays minimal until the pipeline
 *       and frame budget are locked.</li>
 * </ol>
 */
public class FirstPersonWorldDemo extends BaseAppState implements ActionListener {

    // --- chunk sizing (heightmap side is 2^n+1) ----------------------------
    private static final int   CHUNK_VERTS = 65;                       // vertices per chunk side
    private static final int   HALF_VERTS  = (CHUNK_VERTS - 1) / 2;
    private static final float CELL        = 8f;                       // world units between vertices
    private static final float CHUNK_WORLD = (CHUNK_VERTS - 1) * CELL; // world size of a chunk
    private static final int   VIEW_RADIUS = 2;                        // chunks kept around the player

    // --- movement feel -----------------------------------------------------
    private static final float EYE_HEIGHT  = 4f;
    private static final float WALK_SPEED  = 120f;
    private static final float SPRINT_MULT = 2.2f;
    private static final float GRAVITY     = 90f;
    private static final float JUMP_SPEED  = 34f;

    // --- npcs --------------------------------------------------------------
    private static final int   NPC_COUNT     = 8;      // roving agents kept alive near the player
    private static final float NPC_SPEED     = 40f;
    private static final float NPC_TETHER    = 360f;   // steer back toward player past this distance
    private static final float NPC_TURN      = 3.5f;   // radians/sec the model rotates to face travel
    private static final float INTERACT_RANGE = 70f;   // how far the "talk" ray reaches
    private static final float TALK_SECONDS   = 4.5f;  // how long an NPC pauses to face you and talk

    // NPC character model (CesiumMan, CC-BY 4.0 — see Models/CesiumMan/ATTRIBUTION.md)
    private static final String NPC_MODEL     = "Models/CesiumMan/CesiumMan.glb";
    private static final float  NPC_HEIGHT    = 7.5f;  // world units to scale the model to

    private static final String[] NPC_NAMES = {
            "Ada", "Bo", "Cyrus", "Dax", "Esa", "Fen", "Gil", "Hana",
            "Ivo", "Juno", "Kai", "Lux", "Mira", "Nix", "Oria", "Pax"
    };
    private static final String[] NPC_LINES = {
            "Nice weather up on these hills.",
            "Careful — the slopes slow you right down.",
            "I've walked this valley a hundred times.",
            "You're the first face I've seen out here.",
            "Mind the trees, they're everywhere past the ridge.",
            "Keep heading out; the world just keeps going.",
            "Lost track of how far I've wandered.",
            "Fog's rolling in at the edges again."
    };

    private static final ColorRGBA SKY_COLOR = new ColorRGBA(0.53f, 0.73f, 0.92f, 1f);

    private static final String TOGGLE  = "FPW_Toggle";
    private static final String FORWARD = "FPW_Forward";
    private static final String BACK    = "FPW_Back";
    private static final String LEFT    = "FPW_Left";
    private static final String RIGHT   = "FPW_Right";
    private static final String JUMP    = "FPW_Jump";
    private static final String SPRINT  = "FPW_Sprint";
    private static final String INTERACT = "FPW_Interact";

    private SimpleApplication app;
    private Node rootNode;
    private Node guiNode;
    private Camera cam;
    private ViewPort viewPort;
    private InputManager inputManager;
    private AssetManager assetManager;

    private Node worldNode;                 // parent of all loaded chunks
    private final Map<Long, Node> loadedChunks = new HashMap<>();
    private Node npcNode;                    // parent of all wandering NPCs
    private final List<Npc> npcs = new ArrayList<>();
    private final Random npcRng = new Random(0xB0BAL);
    private Spatial npcTemplate;             // loaded character model, cloned per NPC (null -> primitive fallback)
    private float npcModelScale = 1f;
    private float npcFeetOffset = 0f;        // local Y so the model's feet sit at the ground
    private Material terrainMat;
    private Material trunkMat;
    private Material leafMat;
    private DirectionalLight sun;
    private AmbientLight ambient;
    private FilterPostProcessor fpp;        // fog; created on enter, removed on exit
    private BitmapText hint;
    private BitmapText crosshair;
    private BitmapText dialog;              // NPC speech line, shown briefly on the HUD
    private float dialogTimer;

    private boolean active;                 // currently inside the first-person world?

    // movement state
    private boolean mForward, mBack, mLeft, mRight, mJump, mSprint;
    private float verticalVel;
    private boolean onGround;

    // saved Earth-sim state, so exit restores everything exactly
    private final List<Spatial> stashedChildren = new ArrayList<>();
    private final Vector3f savedCamLoc = new Vector3f();
    private final Quaternion savedCamRot = new Quaternion();
    private ColorRGBA savedBgColor;
    private float savedFrustumFar;
    private float savedFlyMoveSpeed;

    @Override
    protected void initialize(Application application) {
        this.app = (SimpleApplication) application;
        this.rootNode = app.getRootNode();
        this.guiNode = app.getGuiNode();
        this.cam = app.getCamera();
        this.viewPort = app.getViewPort();
        this.inputManager = app.getInputManager();
        this.assetManager = app.getAssetManager();

        worldNode = new Node("FirstPersonWorld");
        npcNode = new Node("FirstPersonNpcs");
        worldNode.attachChild(npcNode);
        terrainMat = solidLit(new ColorRGBA(0.28f, 0.55f, 0.24f, 1f));
        trunkMat = solidLit(new ColorRGBA(0.34f, 0.22f, 0.12f, 1f));
        leafMat = solidLit(new ColorRGBA(0.14f, 0.42f, 0.16f, 1f));

        buildLights();
        buildHint();
        loadNpcTemplate();

        inputManager.addMapping(TOGGLE, new KeyTrigger(KeyInput.KEY_F));
        inputManager.addMapping(FORWARD, new KeyTrigger(KeyInput.KEY_W));
        inputManager.addMapping(BACK, new KeyTrigger(KeyInput.KEY_S));
        inputManager.addMapping(LEFT, new KeyTrigger(KeyInput.KEY_A));
        inputManager.addMapping(RIGHT, new KeyTrigger(KeyInput.KEY_D));
        inputManager.addMapping(JUMP, new KeyTrigger(KeyInput.KEY_SPACE));
        inputManager.addMapping(SPRINT, new KeyTrigger(KeyInput.KEY_LSHIFT));
        inputManager.addMapping(INTERACT, new KeyTrigger(KeyInput.KEY_E));
    }

    // ----------------------------------------------------- terrain height fn

    /**
     * Single source of truth for terrain height at any world (x,z). Both the
     * chunk meshes and the player's ground-clamp read from this, so physics is
     * independent of which chunks happen to be loaded. Deterministic — the same
     * coordinate always yields the same height, which is what lets neighbouring
     * chunks meet seamlessly.
     */
    private static float heightAt(float wx, float wz) {
        float h = 0f;
        h += 90f * fbm(wx * 0.0009f, wz * 0.0009f);   // broad rolling hills
        h += 22f * fbm(wx * 0.0040f, wz * 0.0040f);   // medium relief
        h += 5f  * valueNoise(wx * 0.02f, wz * 0.02f); // fine bumpiness
        return h;
    }

    private static float fbm(float x, float z) {
        float sum = 0f, amp = 0.5f, freq = 1f;
        for (int o = 0; o < 4; o++) {
            sum += amp * valueNoise(x * freq, z * freq);
            amp *= 0.5f;
            freq *= 2f;
        }
        return sum; // ~0..1
    }

    private static float valueNoise(float x, float z) {
        int x0 = floor(x), z0 = floor(z);
        float fx = x - x0, fz = z - z0;
        float u = smooth(fx), v = smooth(fz);
        float a = lerp(hash(x0, z0), hash(x0 + 1, z0), u);
        float b = lerp(hash(x0, z0 + 1), hash(x0 + 1, z0 + 1), u);
        return lerp(a, b, v); // 0..1
    }

    private static float hash(int x, int z) {
        int h = x * 374761393 + z * 668265263;
        h = (h ^ (h >> 13)) * 1274126177;
        h ^= (h >> 16);
        return (h & 0xFFFFFF) / (float) 0xFFFFFF; // 0..1
    }

    private static int floor(float v) { return (int) Math.floor(v); }
    private static float smooth(float t) { return t * t * (3f - 2f * t); }
    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    // --------------------------------------------------------- chunk streaming

    private static long chunkKey(int cx, int cz) {
        return ((long) cx << 32) ^ (cz & 0xffffffffL);
    }

    /** Ensure every chunk within VIEW_RADIUS of (pcx,pcz) is loaded, and drop the rest. */
    private void streamChunks(int pcx, int pcz, boolean buildAll) {
        // unload anything outside the ring
        Iterator<Map.Entry<Long, Node>> it = loadedChunks.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Long, Node> e = it.next();
            long k = e.getKey();
            int cx = (int) (k >> 32);
            int cz = (int) (k & 0xffffffffL);
            if (Math.abs(cx - pcx) > VIEW_RADIUS || Math.abs(cz - pcz) > VIEW_RADIUS) {
                e.getValue().removeFromParent();
                it.remove();
            }
        }

        // load missing chunks. On enter we build all at once (a one-time hitch);
        // while walking we add at most the single nearest-missing chunk per frame
        // so streaming never stutters the framerate.
        int bestCx = 0, bestCz = 0, bestDist = Integer.MAX_VALUE;
        boolean found = false;
        for (int dz = -VIEW_RADIUS; dz <= VIEW_RADIUS; dz++) {
            for (int dx = -VIEW_RADIUS; dx <= VIEW_RADIUS; dx++) {
                int cx = pcx + dx, cz = pcz + dz;
                if (loadedChunks.containsKey(chunkKey(cx, cz))) {
                    continue;
                }
                if (buildAll) {
                    createChunk(cx, cz);
                } else {
                    int d = dx * dx + dz * dz;
                    if (d < bestDist) {
                        bestDist = d;
                        bestCx = cx;
                        bestCz = cz;
                        found = true;
                    }
                }
            }
        }
        if (!buildAll && found) {
            createChunk(bestCx, bestCz);
        }
    }

    private void createChunk(int cx, int cz) {
        float[] hm = new float[CHUNK_VERTS * CHUNK_VERTS];
        for (int j = 0; j < CHUNK_VERTS; j++) {
            for (int i = 0; i < CHUNK_VERTS; i++) {
                float wx = cx * CHUNK_WORLD + (i - HALF_VERTS) * CELL;
                float wz = cz * CHUNK_WORLD + (j - HALF_VERTS) * CELL;
                hm[j * CHUNK_VERTS + i] = heightAt(wx, wz);
            }
        }

        TerrainQuad tq = new TerrainQuad("chunk_" + cx + "_" + cz, CHUNK_VERTS, CHUNK_VERTS, hm);
        tq.setMaterial(terrainMat);
        tq.setLocalScale(CELL, 1f, CELL);           // height is already baked in world units
        tq.setLocalTranslation(cx * CHUNK_WORLD, 0f, cz * CHUNK_WORLD);

        Node chunk = new Node("chunkNode_" + cx + "_" + cz);
        chunk.attachChild(tq);
        scatterTrees(chunk, cx, cz);

        worldNode.attachChild(chunk);
        loadedChunks.put(chunkKey(cx, cz), chunk);
    }

    /** Deterministic per-chunk tree scatter (phase 3 taste): same chunk -> same trees. */
    private void scatterTrees(Node chunk, int cx, int cz) {
        Random rng = new Random(chunkKey(cx, cz) * 0x9E3779B97F4A7C15L);
        int count = 5 + rng.nextInt(9);
        float originX = cx * CHUNK_WORLD;
        float originZ = cz * CHUNK_WORLD;

        for (int t = 0; t < count; t++) {
            float x = originX + (rng.nextFloat() - 0.5f) * CHUNK_WORLD;
            float z = originZ + (rng.nextFloat() - 0.5f) * CHUNK_WORLD;
            float base = heightAt(x, z);
            float scale = 0.8f + rng.nextFloat() * 0.9f;

            Node tree = new Node("tree");
            Geometry trunk = new Geometry("trunk", new Box(0.6f, 4f, 0.6f));
            trunk.setMaterial(trunkMat);
            trunk.setLocalTranslation(0f, 4f, 0f);
            tree.attachChild(trunk);

            Geometry canopy = new Geometry("canopy", new Sphere(10, 12, 5f));
            canopy.setMaterial(leafMat);
            canopy.setLocalTranslation(0f, 11f, 0f);
            tree.attachChild(canopy);

            tree.setLocalScale(scale);
            tree.setLocalTranslation(x, base, z);
            chunk.attachChild(tree);
        }
    }

    private Material solidLit(ColorRGBA color) {
        Material m = new Material(assetManager, "Common/MatDefs/Light/Lighting.j3md");
        m.setBoolean("UseMaterialColors", true);
        m.setColor("Diffuse", color);
        m.setColor("Ambient", color.mult(0.4f));
        m.setColor("Specular", ColorRGBA.Black);
        m.setFloat("Shininess", 4f);
        return m;
    }

    // ------------------------------------------------------------------ npcs

    /**
     * Wandering NPCs (phase-3 procedural content, agent flavour). Each is a
     * blocky humanoid ({@link #buildHumanoid}) that roams the terrain: it walks
     * along a heading, re-rolls that heading every few seconds, and is tethered
     * so it steers back toward the player instead of wandering off the streamed
     * area.
     * Kept deliberately simple — no pathfinding or physics, just terrain-clamped
     * steering — so it stays a readable prototype.
     */
    /**
     * Load the character model once as a template; each NPC gets a clone so they
     * animate independently. If the load fails we quietly fall back to the
     * primitive humanoid, so the demo never hard-depends on the downloaded asset.
     */
    private void loadNpcTemplate() {
        try {
            // jme3-plugins is a runtime-only dependency, so resolve its glTF
            // loaders reflectively — they exist at runtime but not compile time.
            registerLoader("com.jme3.scene.plugins.gltf.GltfLoader", "gltf");
            registerLoader("com.jme3.scene.plugins.gltf.GlbLoader", "glb");

            npcTemplate = assetManager.loadModel(NPC_MODEL);
            npcTemplate.updateGeometricState();
            BoundingVolume wb = npcTemplate.getWorldBound();
            if (wb instanceof BoundingBox bb) {
                float height = bb.getYExtent() * 2f;
                if (height > 0.0001f) {
                    npcModelScale = NPC_HEIGHT / height;
                }
                npcFeetOffset = -(bb.getCenter().y - bb.getYExtent()) * npcModelScale;
            }
        } catch (Exception e) {
            npcTemplate = null; // primitive humanoid takes over in spawnNpcs()
        }
    }

    @SuppressWarnings("unchecked")
    private void registerLoader(String className, String extension) throws ClassNotFoundException {
        Class<? extends AssetLoader> loader =
                (Class<? extends AssetLoader>) Class.forName(className);
        assetManager.registerLoader(loader, extension);
    }

    /** A fresh, scaled, ground-aligned NPC figure — the model if available, else primitives. */
    private Node newNpcFigure(ColorRGBA shirt) {
        if (npcTemplate == null) {
            return buildHumanoid(shirt);
        }
        Node model = new Node("npcModel");
        Spatial fig = npcTemplate.clone();
        fig.setLocalScale(npcModelScale);
        fig.setLocalTranslation(0f, npcFeetOffset, 0f);
        playFirstClip(fig);
        model.attachChild(fig);
        return model;
    }

    /** Start the model's first animation clip (its walk cycle) looping. */
    private void playFirstClip(Spatial fig) {
        AnimComposer composer = findAnimComposer(fig);
        if (composer == null) {
            return;
        }
        Collection<String> clips = composer.getAnimClipsNames();
        if (!clips.isEmpty()) {
            composer.setCurrentAction(clips.iterator().next());
        }
    }

    private AnimComposer findAnimComposer(Spatial s) {
        AnimComposer c = s.getControl(AnimComposer.class);
        if (c != null) {
            return c;
        }
        if (s instanceof Node node) {
            for (Spatial child : node.getChildren()) {
                AnimComposer found = findAnimComposer(child);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private void spawnNpcs(Vector3f around) {
        npcNode.detachAllChildren();
        npcs.clear();

        for (int i = 0; i < NPC_COUNT; i++) {
            // each NPC gets a random shirt colour; skin + trousers are derived from it
            ColorRGBA shirt = ColorRGBA.fromRGBA255(
                    60 + npcRng.nextInt(180),
                    60 + npcRng.nextInt(180),
                    60 + npcRng.nextInt(180),
                    255);

            String name = NPC_NAMES[npcRng.nextInt(NPC_NAMES.length)];
            Node model = newNpcFigure(shirt);
            model.setName("npc_" + name + "_" + i);

            // spawn on a ring around the player, dropped onto the terrain
            float angle = npcRng.nextFloat() * FastMath.TWO_PI;
            float dist = 60f + npcRng.nextFloat() * 240f;
            float x = around.x + FastMath.cos(angle) * dist;
            float z = around.z + FastMath.sin(angle) * dist;
            model.setLocalTranslation(x, heightAt(x, z), z);

            float heading = npcRng.nextFloat() * FastMath.TWO_PI;
            model.setLocalRotation(new Quaternion().fromAngleAxis(heading, Vector3f.UNIT_Y));

            npcNode.attachChild(model);
            npcs.add(new Npc(model, name, heading, 2f + npcRng.nextFloat() * 3f));
        }
    }

    /**
     * A blocky humanoid built entirely from primitives (head, torso, two arms,
     * two legs) with its feet at y=0, so it needs no imported mesh assets. Faces
     * -Z at rest; {@link #faceYaw} rotates the whole node to steer it.
     */
    private Node buildHumanoid(ColorRGBA shirt) {
        Material skinMat = solidLit(new ColorRGBA(0.82f, 0.66f, 0.55f, 1f));
        Material shirtMat = solidLit(shirt);
        Material pantsMat = solidLit(shirt.mult(0.45f));

        Node model = new Node("humanoid");

        // legs (feet on the ground)
        Geometry legL = box(0.32f, 1.6f, 0.32f, pantsMat);
        legL.setLocalTranslation(-0.45f, 1.6f, 0f);
        Geometry legR = box(0.32f, 1.6f, 0.32f, pantsMat);
        legR.setLocalTranslation(0.45f, 1.6f, 0f);

        // torso
        Geometry torso = box(0.9f, 1.6f, 0.5f, shirtMat);
        torso.setLocalTranslation(0f, 4.4f, 0f);

        // arms down the sides
        Geometry armL = box(0.28f, 1.5f, 0.3f, shirtMat);
        armL.setLocalTranslation(-1.18f, 4.4f, 0f);
        Geometry armR = box(0.28f, 1.5f, 0.3f, shirtMat);
        armR.setLocalTranslation(1.18f, 4.4f, 0f);

        // head on a short neck
        Geometry head = new Geometry("head", new Sphere(12, 14, 0.78f));
        head.setMaterial(skinMat);
        head.setLocalTranslation(0f, 6.75f, 0f);

        for (Geometry part : new Geometry[]{legL, legR, torso, armL, armR, head}) {
            model.attachChild(part);
        }
        return model;
    }

    private Geometry box(float hx, float hy, float hz, Material mat) {
        Geometry g = new Geometry("part", new Box(hx, hy, hz));
        g.setMaterial(mat);
        return g;
    }

    private void updateNpcs(float tpf, Vector3f playerPos) {
        for (Npc npc : npcs) {
            Vector3f p = npc.model.getLocalTranslation();
            float dx = playerPos.x - p.x;
            float dz = playerPos.z - p.z;

            // if we're mid-conversation, stand still and face the player
            if (npc.talkTimer > 0f) {
                npc.talkTimer -= tpf;
                faceYaw(npc, FastMath.atan2(dz, dx), tpf);
                continue;
            }

            // decide heading: re-roll periodically, or steer home if too far out
            npc.changeTimer -= tpf;
            float distToPlayer = FastMath.sqrt(dx * dx + dz * dz);
            if (distToPlayer > NPC_TETHER) {
                npc.heading = FastMath.atan2(dz, dx);
                npc.changeTimer = 2f + npcRng.nextFloat() * 3f;
            } else if (npc.changeTimer <= 0f) {
                npc.heading = npcRng.nextFloat() * FastMath.TWO_PI;
                npc.changeTimer = 2f + npcRng.nextFloat() * 3f;
            }

            // walk along the heading, clamped to the terrain surface
            float nx = p.x + FastMath.cos(npc.heading) * NPC_SPEED * tpf;
            float nz = p.z + FastMath.sin(npc.heading) * NPC_SPEED * tpf;
            npc.model.setLocalTranslation(nx, heightAt(nx, nz), nz);

            // ease the model's facing toward its travel direction
            faceYaw(npc, npc.heading, tpf);
        }
    }

    /** Rotate an NPC smoothly so it faces the given travel heading. */
    private void faceYaw(Npc npc, float heading, float tpf) {
        float targetYaw = -heading + FastMath.HALF_PI;
        npc.yaw += FastMath.clamp(wrapAngle(targetYaw - npc.yaw), -NPC_TURN * tpf, NPC_TURN * tpf);
        npc.model.setLocalRotation(new Quaternion().fromAngleAxis(npc.yaw, Vector3f.UNIT_Y));
    }

    /**
     * Fire a ray straight out of the camera; if it hits an NPC within range,
     * that NPC pauses to face the player and a line of its dialogue is shown.
     */
    private void tryInteract() {
        Ray ray = new Ray(cam.getLocation(), cam.getDirection());
        CollisionResults results = new CollisionResults();
        npcNode.collideWith(ray, results);
        if (results.size() == 0) {
            return;
        }
        CollisionResult hit = results.getClosestCollision();
        if (hit.getDistance() > INTERACT_RANGE) {
            showDialog("(too far away to talk)");
            return;
        }
        Npc npc = npcForSpatial(hit.getGeometry());
        if (npc == null) {
            return;
        }
        npc.talkTimer = TALK_SECONDS;
        showDialog(npc.name + ": " + NPC_LINES[npcRng.nextInt(NPC_LINES.length)]);
    }

    /** Walk up from a hit geometry to the NPC whose model contains it. */
    private Npc npcForSpatial(Spatial hit) {
        for (Npc npc : npcs) {
            for (Spatial s = hit; s != null; s = s.getParent()) {
                if (s == npc.model) {
                    return npc;
                }
            }
        }
        return null;
    }

    private void showDialog(String text) {
        dialog.setText(text);
        dialogTimer = TALK_SECONDS;
    }

    /** Shortest signed angle equivalent to {@code a}, in (-pi, pi]. */
    private static float wrapAngle(float a) {
        while (a > FastMath.PI) a -= FastMath.TWO_PI;
        while (a < -FastMath.PI) a += FastMath.TWO_PI;
        return a;
    }

    /** One roving agent: its model plus the tiny bit of steering state it carries. */
    private static final class Npc {
        final Node model;
        final String name;
        float heading;      // direction of travel, radians
        float yaw;          // current facing, eased toward heading
        float changeTimer;  // seconds until the next heading re-roll
        float talkTimer;    // >0 while paused to face the player and talk

        Npc(Node model, String name, float heading, float changeTimer) {
            this.model = model;
            this.name = name;
            this.heading = heading;
            this.yaw = -heading + FastMath.HALF_PI;
            this.changeTimer = changeTimer;
        }
    }

    private void buildLights() {
        sun = new DirectionalLight();
        sun.setDirection(new Vector3f(-0.5f, -0.75f, -0.45f).normalizeLocal());
        sun.setColor(ColorRGBA.White.mult(1.1f));

        ambient = new AmbientLight();
        ambient.setColor(new ColorRGBA(0.45f, 0.5f, 0.55f, 1f));
    }

    private void buildHint() {
        BitmapFont font = assetManager.loadFont("Interface/Fonts/Default.fnt");

        hint = new BitmapText(font);
        hint.setSize(font.getCharSet().getRenderedSize());
        hint.setColor(ColorRGBA.White);
        hint.setText("First-person world (endless, streamed, NPCs roaming)  -  WASD move, "
                + "mouse look, Space jump, Shift sprint,  E talk,  F to exit");
        hint.setLocalTranslation(12f, hint.getLineHeight() + 8f, 0f);

        // centre-screen aiming reticle for lining up an NPC to talk to
        crosshair = new BitmapText(font);
        crosshair.setSize(font.getCharSet().getRenderedSize());
        crosshair.setColor(ColorRGBA.White);
        crosshair.setText("+");
        crosshair.setLocalTranslation(
                cam.getWidth() * 0.5f - crosshair.getLineWidth() * 0.5f,
                cam.getHeight() * 0.5f + crosshair.getLineHeight() * 0.5f,
                0f);

        // NPC speech line, parked just above the hint; shown only while talking
        dialog = new BitmapText(font);
        dialog.setSize(font.getCharSet().getRenderedSize() * 1.1f);
        dialog.setColor(ColorRGBA.Yellow);
        dialog.setLocalTranslation(12f, hint.getLineHeight() * 3f + 8f, 0f);
    }

    // --------------------------------------------------------------- toggle

    private void enterWorld() {
        // stash and hide the entire Earth scene
        stashedChildren.clear();
        stashedChildren.addAll(rootNode.getChildren());
        for (Spatial s : stashedChildren) {
            rootNode.detachChild(s);
        }

        rootNode.attachChild(worldNode);
        rootNode.addLight(sun);
        rootNode.addLight(ambient);
        guiNode.attachChild(hint);
        guiNode.attachChild(crosshair);
        dialogTimer = 0f;

        // save camera / fly-cam / background so exit is a clean restore
        savedCamLoc.set(cam.getLocation());
        savedCamRot.set(cam.getRotation());
        savedFrustumFar = cam.getFrustumFar();
        savedBgColor = viewPort.getBackgroundColor().clone();
        savedFlyMoveSpeed = app.getFlyByCamera().getMoveSpeed();

        viewPort.setBackgroundColor(SKY_COLOR);
        cam.setFrustumFar(4000f);

        // cheap distance fog, tuned to swallow chunk pop-in near the view edge
        fpp = new FilterPostProcessor(assetManager);
        FogFilter fog = new FogFilter(SKY_COLOR, 1.6f, 1350f);
        fpp.addFilter(fog);
        viewPort.addProcessor(fpp);

        // fly-cam handles mouse-look; we do the ground-clamped walking ourselves,
        // so zero its move speed and capture the mouse.
        app.getFlyByCamera().setMoveSpeed(0f);
        app.getFlyByCamera().setDragToRotate(false);
        inputManager.setCursorVisible(false);

        // build the initial neighbourhood so there is ground the instant we enter
        streamChunks(0, 0, true);

        float startH = heightAt(0f, 0f) + EYE_HEIGHT;
        cam.setLocation(new Vector3f(0f, startH, 0f));
        cam.lookAtDirection(new Vector3f(0f, -0.15f, -1f).normalizeLocal(), Vector3f.UNIT_Y);

        spawnNpcs(cam.getLocation());

        verticalVel = 0f;
        onGround = true;
        mForward = mBack = mLeft = mRight = mJump = mSprint = false;
        active = true;
    }

    private void exitWorld() {
        active = false;

        // tear down streamed chunks
        for (Node chunk : loadedChunks.values()) {
            chunk.removeFromParent();
        }
        loadedChunks.clear();

        // tear down NPCs
        npcNode.detachAllChildren();
        npcs.clear();

        worldNode.removeFromParent();
        rootNode.removeLight(sun);
        rootNode.removeLight(ambient);
        hint.removeFromParent();
        crosshair.removeFromParent();
        dialog.removeFromParent();

        if (fpp != null) {
            viewPort.removeProcessor(fpp);
            fpp = null;
        }

        for (Spatial s : stashedChildren) {
            rootNode.attachChild(s);
        }
        stashedChildren.clear();

        // restore camera / fly-cam / background exactly as they were
        cam.setLocation(savedCamLoc);
        cam.setRotation(savedCamRot);
        cam.setFrustumFar(savedFrustumFar);
        if (savedBgColor != null) {
            viewPort.setBackgroundColor(savedBgColor);
        }
        app.getFlyByCamera().setMoveSpeed(savedFlyMoveSpeed);
        app.getFlyByCamera().setDragToRotate(true);
        inputManager.setCursorVisible(true);
    }

    // ---------------------------------------------------------------- input

    @Override
    public void onAction(String name, boolean pressed, float tpf) {
        if (TOGGLE.equals(name)) {
            if (pressed) {
                if (active) {
                    exitWorld();
                } else {
                    enterWorld();
                }
            }
            return;
        }
        if (!active) {
            return;
        }
        switch (name) {
            case FORWARD -> mForward = pressed;
            case BACK -> mBack = pressed;
            case LEFT -> mLeft = pressed;
            case RIGHT -> mRight = pressed;
            case SPRINT -> mSprint = pressed;
            case JUMP -> mJump = pressed;
            case INTERACT -> { if (pressed) tryInteract(); }
            default -> { }
        }
    }

    @Override
    public void update(float tpf) {
        if (!active) {
            return;
        }

        Vector3f pos = cam.getLocation().clone();

        // stream terrain around the player (nearest-missing chunk per frame)
        streamChunks(Math.round(pos.x / CHUNK_WORLD), Math.round(pos.z / CHUNK_WORLD), false);

        // horizontal movement relative to where we're looking (flattened to XZ)
        Vector3f forward = cam.getDirection().clone();
        forward.y = 0f;
        forward.normalizeLocal();
        Vector3f left = cam.getLeft().clone();
        left.y = 0f;
        left.normalizeLocal();

        Vector3f move = new Vector3f();
        if (mForward) move.addLocal(forward);
        if (mBack) move.subtractLocal(forward);
        if (mLeft) move.addLocal(left);
        if (mRight) move.subtractLocal(left);

        if (move.lengthSquared() > 0f) {
            // traversal/balance mechanic: steeper ground is slower going
            float slope = slopeAt(pos.x, pos.z);
            float speedFactor = clamp(1f - slope * 0.8f, 0.35f, 1f);
            float speed = WALK_SPEED * (mSprint ? SPRINT_MULT : 1f) * speedFactor;
            move.normalizeLocal().multLocal(speed * tpf);
            pos.x += move.x;
            pos.z += move.z;
        }

        float groundY = heightAt(pos.x, pos.z) + EYE_HEIGHT;

        if (mJump && onGround) {
            verticalVel = JUMP_SPEED;
            onGround = false;
        }

        if (onGround) {
            pos.y = groundY;
        } else {
            verticalVel -= GRAVITY * tpf;
            pos.y += verticalVel * tpf;
            if (pos.y <= groundY) {
                pos.y = groundY;
                verticalVel = 0f;
                onGround = true;
            }
        }

        cam.setLocation(pos);

        // roam the NPCs after the player's position for this frame is settled
        updateNpcs(tpf, pos);

        // fade the speech line out after it has been up for a moment
        if (dialogTimer > 0f) {
            dialogTimer -= tpf;
            if (dialog.getParent() == null) {
                guiNode.attachChild(dialog);
            }
            if (dialogTimer <= 0f) {
                dialog.removeFromParent();
            }
        }
    }

    /** Terrain steepness (rise/run) at a world point, via central differences. */
    private float slopeAt(float x, float z) {
        float e = 2f;
        float hx = heightAt(x + e, z) - heightAt(x - e, z);
        float hz = heightAt(x, z + e) - heightAt(x, z - e);
        return (float) Math.sqrt(hx * hx + hz * hz) / (2f * e);
    }

    private static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    // -------------------------------------------------------------- app-state

    @Override
    protected void onEnable() {
        inputManager.addListener(this, TOGGLE, FORWARD, BACK, LEFT, RIGHT, JUMP, SPRINT, INTERACT);
    }

    @Override
    protected void onDisable() {
        inputManager.removeListener(this);
        if (active) {
            exitWorld();
        }
    }

    @Override
    protected void cleanup(Application application) {
        if (active) {
            exitWorld();
        }
        for (String m : new String[]{TOGGLE, FORWARD, BACK, LEFT, RIGHT, JUMP, SPRINT, INTERACT}) {
            if (inputManager.hasMapping(m)) {
                inputManager.deleteMapping(m);
            }
        }
    }
}
