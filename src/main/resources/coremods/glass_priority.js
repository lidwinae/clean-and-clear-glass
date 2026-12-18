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
    var modelManager = 'net/minecraft/client/resources/model/ModelManager';
    var blockModelShaper = 'net/minecraft/client/renderer/block/BlockModelShaper';
    var quad = 'Lnet/minecraft/client/renderer/block/model/BakedQuad;';
    var renderEnv = 'Lnet/optifine/render/RenderEnv;';
    var ctmDesc = '(Lnet/minecraft/world/level/BlockAndTintGetter;'
        + 'Lnet/minecraft/world/level/block/state/BlockState;'
        + 'Lnet/minecraft/core/BlockPos;' + quad + renderEnv + ')[' + quad;

    return {
        'final_glass_models': {
            'target': { 'type': 'CLASS', 'name': 'net.minecraft.client.resources.model.ModelManager' },
            'transformer': function (node) {
                for (var i = 0; i < node.methods.size(); ++i) {
                    var method = node.methods.get(i);
                    var instructions = method.instructions.toArray();
                    for (var j = 0; j < instructions.length; ++j) {
                        var call = instructions[j];
                        if (call.getOpcode() === Opcodes.INVOKEVIRTUAL && call.owner === blockModelShaper
                            && (call.name === 'replaceCache' || call.name === 'm_245515_')
                            && call.desc === '(Ljava/util/Map;)V') {
                            // Stack: [shaper, stateModelCache]. Reconcile both caches after BakingCompleted.
                            var hook = new InsnList();
                            hook.add(new VarInsnNode(Opcodes.ALOAD, 0));
                            hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, client + 'GlassModelHandler',
                                'finishBaking', '(Ljava/util/Map;L' + modelManager + ';)Ljava/util/Map;', false));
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
        'optifine_glass_ctm': {
            'target': { 'type': 'CLASS', 'name': 'net.optifine.ConnectedTextures' },
            'transformer': function (node) {
                for (var i = 0; i < node.methods.size(); ++i) {
                    var method = node.methods.get(i);
                    if (method.name !== 'getConnectedTexture' || method.desc !== ctmDesc
                        || (method.access & Opcodes.ACC_STATIC) === 0) continue;
                    // Reuse OptiFine's result array. Other quads still use its CTM.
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
