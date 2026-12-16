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
data['client'].extend(['CommandBoxAccessor', 'DebugColumnMixin', 'TooltipAccessor'])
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
    code = re.sub(r'(SimpleSoundInstance\.forUI\((?:net\.minecraft\.sounds\.)?SoundEvents\.\w+,\s*[\d.]+f)\)',r'\1,0.25f)',code)
    code = code.replace('GuiPipeline.GUI_TEXTURED', 'GuiPipeline.TEXTURED')
    code = code.replace('b.visible=false;', 'b.setVisible(false);')
    if file.name=='ShoreHud.java':
        code=code.replace('(ctx,tick)->', 'ctx->').replace('vanilla.extractRenderState(ctx,tick)', 'vanilla.extractRenderState(ctx)')
    if file.name=='HandledScreenMixin.java':
        code=code.replace('import java.util.*;', '''import java.util.*;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;''')
        start=code.index('@Shadow private Slot ')
        end=code.index(';',code.index('@Shadow protected abstract boolean hasClickedOutside',start))+1
        code=code[:start]+'''@Shadow @Final private List<SlotGroup> slotGroups;
    @Shadow protected abstract void slotClicked(SlotWidget widget, int slotId, int button, ContainerInput type);
    @Shadow protected abstract boolean hasClickedOutside(double mx, double my);

    @Unique private Slot shore$findSlot(double mx, double my) {
        for (var group : slotGroups)
            for (var widget : group.children())
                if (widget.isMouseOver(mx, my)) return widget.slot();
        return null;
    }

    @Unique private void shore$clickWidget(Slot slot, int id, int button, ContainerInput type) {
        for (var group : slotGroups) {
            for (var widget : group.children()) {
                if (widget.slot() == slot) {
                    slotClicked(widget, id, button, type);
                    return;
                }
            }
        }
    }'''+code[end:]
        code=code.replace('slotClicked(slot,','shore$clickWidget(slot,').replace('getHoveredSlot(', 'shore$findSlot(')
        code=code.replace('hasClickedOutside(mx,my,leftPos,topPos)','hasClickedOutside(mx,my)')
        code=code.replace('shore$poll(GuiGraphicsExtractor ctx,int mx,int my,float delta,CallbackInfo ci){',
                          'shore$poll(GuiGraphicsExtractor ctx,CallbackInfo ci){int mx=ctx.mouseX(),my=ctx.mouseY();')
        start=code.index('    @Inject(method="mouseScrolled"')
        end=code.index('    @Unique private List<Slot>',start)
        wheel=code[code.index('        Config c=',start):end]
        wheel=wheel.replace('return;', 'return super.mouseScrolled(mx,my,horizontal,vertical);')
        wheel=wheel.replace('cir.setReturnValue(true);','return true;\n        return super.mouseScrolled(mx,my,horizontal,vertical);')
        code=code[:start]+'''    @Override public boolean mouseScrolled(double mx,double my,double horizontal,double vertical){
'''+wheel+code[end:]
        start=code.index('    @Inject(method="extractTooltip"')
        code=code[:start]+'''    @Inject(method="extractRenderState",at=@At("TAIL"))
    private void shore$shulkerTooltip(GuiGraphicsExtractor ctx,CallbackInfo ci){
        if (!menu.getCarried().isEmpty()) { shore$tooltip.clear(); return; }
        int mx=ctx.mouseX(), my=ctx.mouseY();
        Slot slot=shore$findSlot(mx,my);
        var access=(TooltipAccessor)(Object)ctx;
        Runnable previous=access.shore$getTooltip();
        access.shore$setTooltip(null);
        if (!shore$tooltip.render(ctx,slot==null?ItemStack.EMPTY:slot.getItem(),mx,my,width,height))
            access.shore$setTooltip(previous);
    }
}
'''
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
        code=re.sub(r'new oshi\.SystemInfo\(\).*?\.strip\(\)', 'net.minecraft.client.gui.components.debug.DebugEntrySystemSpecs.getCpuInfo()',code)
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
