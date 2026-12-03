package com.raishxn.gtna.common.machine.multiblock.originals.ui;

import net.minecraft.client.gui.GuiGraphics;

import java.util.function.Supplier;

/**
 * A painter made on first draw.
 * <p>
 * EN: The dedicated server builds the same screen as the client to sync it, and creating a painter lambda there
 * EN: resolves GuiGraphics (a client class) and fails. The server only makes this holder; the real lambda is created
 * EN: by the supplier on the first draw, which only happens on the client.
 * PT: O servidor dedicado monta a mesma tela que o cliente para sincronizar, e criar um lambda de painter ali resolve
 * PT: GuiGraphics (classe de cliente) e falha. O servidor só cria este invólucro; o lambda de verdade é criado pelo
 * PT: fornecedor no primeiro desenho, que só acontece no cliente.
 * ZH: 专用服务器会构建与客户端相同的界面用于同步，在那里创建绘制 lambda 会解析客户端类 GuiGraphics 而失败。
 * ZH: 服务器只创建此容器；真正的 lambda 在首次绘制时由 supplier 创建，而绘制只发生在客户端。
 */
public final class LazyPainter implements OriginalScreen.Painter {

    private final Supplier<OriginalScreen.Painter> supplier;
    private OriginalScreen.Painter painter;

    public LazyPainter(Supplier<OriginalScreen.Painter> supplier) {
        this.supplier = supplier;
    }

    @Override
    public void paint(GuiGraphics g, int x, int y) {
        if (painter == null) painter = supplier.get();
        painter.paint(g, x, y);
    }
}
