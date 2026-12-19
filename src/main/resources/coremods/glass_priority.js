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

    return {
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
