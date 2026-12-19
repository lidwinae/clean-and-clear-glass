package lidwinae.clean.and.clear.glass.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.apache.logging.log4j.LogManager;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;

/** Adds world/position context to the vanilla model lookup without replacing the renderer. */
public final class GlassTransformer implements IClassTransformer {
    private static final String DISPATCHER = "net.minecraft.client.renderer.BlockRendererDispatcher";
    private static final String STATE = "Lnet/minecraft/block/state/IBlockState;";
    private static final String WORLD = "Lnet/minecraft/world/IBlockAccess;";
    private static final String POS = "Lnet/minecraft/util/math/BlockPos;";
    private static final String MODEL = "Lnet/minecraft/client/renderer/block/model/IBakedModel;";
    private static final String HOOK = "lidwinae/clean/and/clear/glass/client/GlassModels";
    private static final String QUAD_MARKER = "lidwinae/clean/and/clear/glass/core/ConnectedGlassQuad";
    private static final String OPTIFINE_CTM = "net.optifine.ConnectedTextures";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null) return null;
        if (OPTIFINE_CTM.equals(transformedName) || OPTIFINE_CTM.equals(name)) {
            return protectConnectedQuads(bytes);
        }
        if ("net.minecraftforge.client.ForgeHooksClient".equals(transformedName)) {
            return finishBakingLast(bytes);
        }
        if ("team.chisel.ctm.client.asm.CTMCoreMethods".equals(transformedName)) {
            return protectGlassLayers(bytes);
        }
        if (!DISPATCHER.equals(transformedName)) return bytes;
        ClassNode type = new ClassNode();
        new ClassReader(bytes).accept(type, 0);
        boolean applied = false;
        for (Object entry : type.methods) {
            MethodNode method = (MethodNode) entry;
            // 1.12.2 resolves actual/extended state inside renderBlock instead of a world-aware model getter.
            if (method.name.equals("renderBlock") || method.name.equals("func_175018_a")) {
                for (AbstractInsnNode instruction : method.instructions.toArray()) {
                    if (instruction instanceof MethodInsnNode) {
                        MethodInsnNode call = (MethodInsnNode) instruction;
                        if (call.desc.equals("(" + STATE + ")" + MODEL)) {
                            method.instructions.insert(call, hook(1, 3, 2));
                            applied = true;
                        }
                    }
                }
            }
            // The breaking overlay obtains its model through a separate lookup.
            if (method.name.equals("renderBlockDamage") || method.name.equals("func_175020_a")) {
                for (AbstractInsnNode instruction : method.instructions.toArray()) {
                    if (instruction instanceof MethodInsnNode) {
                        MethodInsnNode call = (MethodInsnNode) instruction;
                        if (call.desc.equals("(" + STATE + ")" + MODEL)) {
                            method.instructions.insert(call, hook(1, 4, 2));
                        }
                    }
                }
            }
        }
        if (!applied) {
            LogManager.getLogger("CleanAndClearGlass").warn("Glass model hook target not found; keeping the original renderer.");
            return bytes;
        }
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        type.accept(writer);
        LogManager.getLogger("CleanAndClearGlass").info("Installed legacy glass model hook.");
        return writer.toByteArray();
    }

    /** Install glass items after Forge's bake event listeners and post-bake validation. */
    private static byte[] finishBakingLast(byte[] bytes) {
        ClassNode type = new ClassNode();
        new ClassReader(bytes).accept(type, 0);
        for (Object entry : type.methods) {
            MethodNode method = (MethodNode) entry;
            if (!method.name.equals("onModelBake") || !method.desc.equals("(Lnet/minecraft/client/renderer/block/model/ModelManager;Lnet/minecraft/util/registry/IRegistry;Lnet/minecraftforge/client/model/ModelLoader;)V")) continue;
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                if (instruction.getOpcode() != Opcodes.RETURN) continue;
                InsnList hook = new InsnList();
                hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
                hook.add(new VarInsnNode(Opcodes.ALOAD, 1));
                hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, "finishBaking",
                        "(Lnet/minecraft/client/renderer/block/model/ModelManager;Lnet/minecraft/util/registry/IRegistry;)V", false));
                method.instructions.insertBefore(instruction, hook);
            }
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            type.accept(writer);
            LogManager.getLogger("CleanAndClearGlass").info("Installed final glass model baking hook.");
            return writer.toByteArray();
        }
        LogManager.getLogger("CleanAndClearGlass").warn("Final glass item baking hook target not found.");
        return bytes;
    }

    /** Chisel CTM may choose an extra render layer before our model dispatcher runs. */
    private static byte[] protectGlassLayers(byte[] bytes) {
        ClassNode type = new ClassNode();
        new ClassReader(bytes).accept(type, 0);
        for (Object entry : type.methods) {
            MethodNode method = (MethodNode) entry;
            if (!method.name.equals("canRenderInLayer") || !method.desc.equals("(" + STATE
                    + "Lnet/minecraft/util/BlockRenderLayer;)Ljava/lang/Boolean;")
                    || (method.access & Opcodes.ACC_STATIC) == 0) continue;
            LabelNode original = new LabelNode();
            InsnList guard = new InsnList();
            guard.add(new VarInsnNode(Opcodes.ALOAD, 0));
            guard.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, "ownsGlass", "(" + STATE + ")Z", false));
            guard.add(new JumpInsnNode(Opcodes.IFEQ, original));
            // Null tells CTM's caller to use the block's original render layer.
            guard.add(new InsnNode(Opcodes.ACONST_NULL));
            guard.add(new InsnNode(Opcodes.ARETURN));
            guard.add(original);
            guard.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            method.instructions.insert(guard);
            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            type.accept(writer);
            LogManager.getLogger("CleanAndClearGlass").info("Installed Chisel CTM glass layer priority hook.");
            return writer.toByteArray();
        }
        return bytes;
    }

    /** OptiFine may match vanilla glass by block ID even when our sprites differ.
     *  Return an already-connected quad unchanged before any of its CTM rules run.
     *  No OptiFine classes are referenced by the mod when OptiFine is absent. */
    private static byte[] protectConnectedQuads(byte[] bytes) {
        ClassNode type = new ClassNode();
        new ClassReader(bytes).accept(type, 0);
        for (Object entry : type.methods) {
            MethodNode method = (MethodNode) entry;
            if (!method.name.equals("getConnectedTexture") || (method.access & Opcodes.ACC_STATIC) == 0) continue;
            Type[] arguments = Type.getArgumentTypes(method.desc);
            Type result = Type.getReturnType(method.desc);
            if (arguments.length != 5 || arguments[3].getSort() != Type.OBJECT
                    || result.getSort() != Type.ARRAY || result.getDimensions() != 1
                    || !result.getElementType().equals(arguments[3])
                    || !"net/optifine/render/RenderEnv".equals(arguments[4].getInternalName())) continue;
            if (!arguments[3].getInternalName().equals("net/minecraft/client/renderer/block/model/BakedQuad")
                    && !arguments[3].getInternalName().equals("bvp")) continue;

            // All parameters are references in OptiFine 1.12.2's public CTM entry point.
            boolean referenceArguments = true;
            for (Type argument : arguments) referenceArguments &= argument.getSort() == Type.OBJECT;
            if (!referenceArguments) continue;

            LabelNode vanilla = new LabelNode();
            InsnList guard = new InsnList();
            guard.add(new VarInsnNode(Opcodes.ALOAD, 3));
            guard.add(new TypeInsnNode(Opcodes.INSTANCEOF, QUAD_MARKER));
            guard.add(new JumpInsnNode(Opcodes.IFEQ, vanilla));
            guard.add(new InsnNode(Opcodes.ICONST_1));
            guard.add(new TypeInsnNode(Opcodes.ANEWARRAY, arguments[3].getInternalName()));
            guard.add(new InsnNode(Opcodes.DUP));
            guard.add(new InsnNode(Opcodes.ICONST_0));
            guard.add(new VarInsnNode(Opcodes.ALOAD, 3));
            guard.add(new InsnNode(Opcodes.AASTORE));
            guard.add(new InsnNode(Opcodes.ARETURN));
            guard.add(vanilla);
            guard.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            method.instructions.insert(guard);

            ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            type.accept(writer);
            LogManager.getLogger("CleanAndClearGlass").info("Installed OptiFine CTM priority hook for C&CG quads.");
            return writer.toByteArray();
        }
        LogManager.getLogger("CleanAndClearGlass").warn("OptiFine CTM entry point not recognized; keeping its original behavior.");
        return bytes;
    }

    private static InsnList hook(int state, int world, int pos) {
        InsnList instructions = new InsnList();
        instructions.add(new VarInsnNode(Opcodes.ALOAD, state));
        instructions.add(new VarInsnNode(Opcodes.ALOAD, world));
        instructions.add(new VarInsnNode(Opcodes.ALOAD, pos));
        instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, "connectedModel",
                "(" + MODEL + STATE + WORLD + POS + ")" + MODEL, false));
        return instructions;
    }
}
