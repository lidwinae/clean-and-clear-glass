function initializeCoreMod() {
    var ASMAPI = Java.type('net.minecraftforge.coremod.api.ASMAPI');
    var Opcodes = Java.type('org.objectweb.asm.Opcodes');
    var InsnList = Java.type('org.objectweb.asm.tree.InsnList');
    var InsnNode = Java.type('org.objectweb.asm.tree.InsnNode');
    var VarInsnNode = Java.type('org.objectweb.asm.tree.VarInsnNode');
    var MethodInsnNode = Java.type('org.objectweb.asm.tree.MethodInsnNode');
    var TypeInsnNode = Java.type('org.objectweb.asm.tree.TypeInsnNode');
    var JumpInsnNode = Java.type('org.objectweb.asm.tree.JumpInsnNode');
    var LabelNode = Java.type('org.objectweb.asm.tree.LabelNode');
    var client = 'lidwinae/clean/and/clear/glass/client/';
    var modelManager = 'net/minecraft/client/renderer/model/ModelManager';
    var modelBakery = 'net/minecraft/client/renderer/model/ModelBakery';
    var quad = 'Lnet/minecraft/client/renderer/model/BakedQuad;';
    var renderEnv = 'Lnet/optifine/render/RenderEnv;';
    var ctmDesc = '(Lnet/minecraft/world/IBlockDisplayReader;Lnet/minecraft/block/BlockState;'
        + 'Lnet/minecraft/util/math/BlockPos;' + quad + renderEnv + ')[' + quad;

    var renderer = client + 'AccurateGlassRenderer';
    var matrix = 'Lcom/mojang/blaze3d/matrix/MatrixStack;';
    var layer = 'Lnet/minecraft/client/renderer/RenderType;';
    var frustum = 'Lnet/minecraft/client/renderer/culling/ClippingHelper;';
    var world = 'Lnet/minecraft/world/IBlockDisplayReader;';
    var state = 'Lnet/minecraft/block/BlockState;';
    var pos = 'Lnet/minecraft/util/math/BlockPos;';
    var model = 'Lnet/minecraft/client/renderer/model/IBakedModel;';
    var data = 'Lnet/minecraftforge/client/model/data/IModelData;';

    return {
        'accurate_glass_capture': {
            'target': { 'type': 'CLASS', 'name': 'me.jellysquid.mods.sodium.client.render.pipeline.BlockRenderer' },
            'transformer': function (node) {
                for (var i = 0; i < node.methods.size(); ++i) {
                    var method = node.methods.get(i);
                    if (method.name !== 'renderModel' || method.desc !== '(' + world + state + pos + model
                        + 'Lme/jellysquid/mods/sodium/client/render/chunk/compile/buffers/ChunkModelBuffers;ZJ' + data + ')Z') continue;
                    var original = new LabelNode();
                    var hook = new InsnList();
                    for (var n = 1; n <= 4; ++n) hook.add(new VarInsnNode(Opcodes.ALOAD, n));
                    hook.add(new VarInsnNode(Opcodes.ILOAD, 6));
                    hook.add(new VarInsnNode(Opcodes.LLOAD, 7));
                    hook.add(new VarInsnNode(Opcodes.ALOAD, 9));
                    hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, renderer, 'capture',
                        '(' + world + state + pos + model + 'ZJ' + data + ')Z', false));
                    hook.add(new JumpInsnNode(Opcodes.IFEQ, original));
                    hook.add(new InsnNode(Opcodes.ICONST_0));
                    hook.add(new InsnNode(Opcodes.IRETURN));
                    hook.add(original);
                    method.instructions.insert(hook);
                    ASMAPI.log('INFO', 'C&CG: installed accurate glass capture hook');
                    return node;
                }
                ASMAPI.log('WARN', 'C&CG: accurate glass capture target not recognized');
                return node;
            }
        },
        'accurate_glass_pass': {
            'target': { 'type': 'CLASS', 'name': 'me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer' },
            'transformer': function (node) {
                for (var i = 0; i < node.methods.size(); ++i) {
                    var method = node.methods.get(i);
                    if (method.name === 'updateChunks' && method.desc === '(Lnet/minecraft/client/renderer/ActiveRenderInfo;' + frustum + 'ZIZ)V') {
                        var hook = new InsnList();
                        hook.add(new VarInsnNode(Opcodes.ALOAD, 2));
                        hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, renderer, 'setFrustum', '(' + frustum + ')V', false));
                        method.instructions.insert(hook);
                    }
                    if (method.name !== 'drawChunkLayer' || method.desc !== '(' + layer + matrix + 'DDD)V') continue;
                    var instructions = method.instructions.toArray();
                    for (var j = 0; j < instructions.length; ++j) {
                        if (instructions[j].getOpcode() !== Opcodes.RETURN) continue;
                        var draw = new InsnList();
                        draw.add(new VarInsnNode(Opcodes.ALOAD, 1));
                        draw.add(new VarInsnNode(Opcodes.ALOAD, 2));
                        draw.add(new VarInsnNode(Opcodes.DLOAD, 3));
                        draw.add(new VarInsnNode(Opcodes.DLOAD, 5));
                        draw.add(new VarInsnNode(Opcodes.DLOAD, 7));
                        draw.add(new MethodInsnNode(Opcodes.INVOKESTATIC, renderer, 'draw', '(' + layer + matrix + 'DDD)V', false));
                        method.instructions.insertBefore(instructions[j], draw);
                    }
                    ASMAPI.log('INFO', 'C&CG: installed accurate glass render-pass hook');
                }
                return node;
            }
        },
        'final_glass_models': {
            'target': { 'type': 'CLASS', 'name': 'net.minecraft.client.renderer.model.ModelManager' },
            'transformer': function (node) {
                for (var i = 0; i < node.methods.size(); ++i) {
                    var method = node.methods.get(i);
                    var instructions = method.instructions.toArray();
                    for (var j = 0; j < instructions.length; ++j) {
                        var call = instructions[j];
                        if (call.getOpcode() === Opcodes.INVOKEVIRTUAL
                            && call.owner === 'net/minecraft/client/renderer/BlockModelShapes'
                            && (call.name === 'rebuildCache' || call.name === 'func_178124_c')
                            && call.desc === '()V') {
                            // Finish after all model-bake listeners and before caching the block models.
                            var hook = new InsnList();
                            hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
                            hook.add(new VarInsnNode(Opcodes.ALOAD, 1));
                            hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, client + 'GlassModelHandler',
                                'finishBaking', '(L' + modelManager + ';L' + modelBakery + ';)V', false));
                            method.instructions.insertBefore(call, hook);
                            ASMAPI.log('INFO', 'C&CG: installed final glass model priority hook');
                            return node;
                        }
                    }
                }
                ASMAPI.log('ERROR', 'C&CG: final glass model hook target not found');
                return node;
            }
        },
        'glass_render_layer': {
            'target': { 'type': 'CLASS', 'name': 'net.minecraft.client.renderer.RenderTypeLookup' },
            'transformer': function (node) {
                for (var i = 0; i < node.methods.size(); ++i) {
                    var method = node.methods.get(i);
                    if (method.name !== 'canRenderInLayer'
                        || method.desc !== '(Lnet/minecraft/block/BlockState;Lnet/minecraft/client/renderer/RenderType;)Z') continue;
                    var original = new LabelNode();
                    var notEqual = new LabelNode();
                    var guard = new InsnList();
                    guard.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    guard.add(new MethodInsnNode(Opcodes.INVOKESTATIC, client + 'GlassModelHandler',
                        'glassRenderLayer', '(Lnet/minecraft/block/BlockState;)Lnet/minecraft/client/renderer/RenderType;', false));
                    guard.add(new InsnNode(Opcodes.DUP));
                    guard.add(new JumpInsnNode(Opcodes.IFNULL, original));
                    guard.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    guard.add(new JumpInsnNode(Opcodes.IF_ACMPNE, notEqual));
                    guard.add(new InsnNode(Opcodes.ICONST_1));
                    guard.add(new InsnNode(Opcodes.IRETURN));
                    guard.add(notEqual);
                    guard.add(new InsnNode(Opcodes.ICONST_0));
                    guard.add(new InsnNode(Opcodes.IRETURN));
                    guard.add(original);
                    guard.add(new InsnNode(Opcodes.POP));
                    method.instructions.insert(guard);
                    ASMAPI.log('INFO', 'C&CG: installed glass render-layer priority hook');
                    return node;
                }
                ASMAPI.log('WARN', 'C&CG: glass render-layer hook target not recognized');
                return node;
            }
        },
        'optifine_glass_ctm': {
            'target': { 'type': 'CLASS', 'name': 'net.optifine.ConnectedTextures' },
            'transformer': function (node) {
                for (var i = 0; i < node.methods.size(); ++i) {
                    var method = node.methods.get(i);
                    if (method.name !== 'getConnectedTexture' || method.desc !== ctmDesc
                        || (method.access & Opcodes.ACC_STATIC) === 0) continue;
                    var original = new LabelNode();
                    var guard = new InsnList();
                    guard.add(new VarInsnNode(Opcodes.ALOAD, 3));
                    guard.add(new TypeInsnNode(Opcodes.INSTANCEOF, client + 'ConnectedGlassQuad'));
                    guard.add(new JumpInsnNode(Opcodes.IFEQ, original));
                    guard.add(new VarInsnNode(Opcodes.ALOAD, 4));
                    guard.add(new VarInsnNode(Opcodes.ALOAD, 3));
                    guard.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, 'net/optifine/render/RenderEnv',
                        'getArrayQuadsCtm', '(' + quad + ')[' + quad, false));
                    guard.add(new InsnNode(Opcodes.ARETURN));
                    guard.add(original);
                    method.instructions.insert(guard);
                    ASMAPI.log('INFO', 'C&CG: installed OptiFine CTM priority hook');
                    return node;
                }
                ASMAPI.log('WARN', 'C&CG: OptiFine CTM entry point not recognized');
                return node;
            }
        }
    };
}
