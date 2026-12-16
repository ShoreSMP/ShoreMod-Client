"""Adapt the mapped client to Minecraft 26.4's GUI, command and texture APIs."""
import json
import re
from pathlib import Path

base = src / 'net/shoresmp/fabric'
mixins = base / 'mixin'
manifest = res / 'shoremod.mixins.json'
data = json.loads(manifest.read_text())
data['client'].remove('TextureSamplerAccessor')
(mixins / 'TextureSamplerAccessor.java').unlink()
data['client'].extend(['CommandBoxAccessor', 'DebugColumnMixin'])
manifest.write_text(json.dumps(data, indent=2))

for file in base.rglob('*.java'):
    code = file.read_text()
    code = code.replace('net.minecraft.client.renderer.RenderPipelines', 'net.minecraft.client.gui.GuiPipeline')
    code = code.replace('RenderPipelines.GUI_TEXTURED', 'GuiPipeline.TEXTURED')
    code = code.replace('net.minecraft.client.renderer.texture.DynamicTexture', 'net.shoresmp.fabric.ShoreImage')
    code = code.replace('DynamicTexture', 'ShoreImage')
    code = code.replace('.getTextureManager().register(', '.getTextureManager().registerProvider(')
    code = code.replace('SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK,1f)', 'SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK)')
    code = code.replace('SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING,0.6f)', 'SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING,0.6f,0.25f)')
    code = code.replace('.<Void>visit(', '.<Void>visitUnbounded(')
    if file.name=='ShoreCrystals.java':
        code=code.replace('texture.upload();','')
    if file.name=='ShoreShulkerTooltip.java':
        code=code.replace('box.getColor().getTextureDiffuseColor()', 'ShoreImage.dyeRgb(box.getColor())')
    if file.name=='ShoreMotionBlur.java':
        code=code.replace('import net.minecraft.client.renderer.texture.AbstractTexture;', '')
        start=code.index('private static final class HistoryTexture')
        end=code.index('private static Object world',start)
        code=code[:start]+code[end:]
        code=code.replace('mc.getTextureManager().release(frame.id);', '{mc.getTextureManager().release(frame.id);frame.texture.close();}')
    if file.name=='ShoreCommandTreeMixin.java':
        code=code.replace('ClientPacketListener','ClientCommonPacketListenerImpl')
        code=code.replace('((ClientCommonPacketListenerImpl)(Object)this).getCommands()', '((CommandBoxAccessor)(Object)((ClientCommonPacketListenerImpl)(Object)this).commandSuggestions()).shore$dispatcher()')
    if file.name=='CleanDebugMixin.java':
        code=code[:code.index(' @Inject',code.index('shore$debug('))]+'}\n'
    if file.name=='ShoreF3.java':
        code=code.rstrip()[:-1]+"""
    private static String soundStats(net.minecraft.client.Minecraft mc) {
        var fact = new net.minecraft.client.gui.components.debug.DebugFact();
        mc.getSoundManager().fillChannelDebug(fact);
        return fact.result().getString();
    }
    private static String sectionStats(net.minecraft.client.Minecraft mc) {
        var output = new java.util.StringJoiner(" ");
        mc.levelExtractor.sectionStatistics((label, write) -> {
            var fact = new net.minecraft.client.gui.components.debug.DebugFact();
            write.accept(fact);
            output.add(label + " " + fact.result().getString());
        });
        return output.toString();
    }
}
"""
    file.write_text(code)

for template in (root/'scripts/ports/26.4').rglob('*.java'):
    (base/template.relative_to(root/'scripts/ports/26.4')).write_bytes(template.read_bytes())
