package dev.hexlite;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;

/** The guide: a two-page book in a magical style. Steps are pattern names, looked up at draw time. */
public class BookScreen extends Screen {
    private record Spread(String title, String[] steps, String text) {}

    private static final String SELF = "Mind's Reflection";

    private static final String[] TITLES = {"Книга разрушения", "Книга созидания", "Книга взрывов"};

    private static final Spread[][] VOLUMES = {
        {
            new Spread("Книга разрушения", new String[]{},
                "Три книги, три заклинания: эта о разрушении, вторая о созидании, третья о взрывах. В каждой три части: 1 основа (какие фигуры нужны), 2 само заклинание, 3 другие фигуры по теме. Рисуйте посохом: зажмите левую кнопку, ведите по точкам, отпустите. Зелёная точка начало, красная конец, угол любой. Мана: осколок аметиста в инвентаре даёт 10."),
            new Spread("Часть 1. Основа", new String[]{SELF, "One", "Two", "Ten", "Reach"},
                "Mind's Reflection кладёт в стопку (стек) вас. One, Two и Ten кладут числа 1, 2 и 10. Reach берёт вас и число и даёт точку на таком расстоянии перед глазами. Число 1 это блок прямо перед вами, 10 это далеко."),
            new Spread("Часть 2. Сломать блок", new String[]{SELF, "One", "Reach", "Break Block"},
                "Рисуйте по порядку: вы, число 1, Reach и Break Block. Блок перед вами сломается. Хотите дальше, вместо One рисуйте Two или Ten. Цена: 5 маны."),
            new Spread("Часть 3. Ещё разрушение", new String[]{"Excavate", "Hex Bolt", "Smite", "Chill"},
                "Excavate вырывает куб 3 на 3 на 3 (25 маны). Hex Bolt бьёт существ возле точки, но не игроков (10). Smite бьёт молнией (12). Chill замедляет существ (6). Всем нужна точка: вы, число, Reach, затем фигура."),
        },
        {
            new Spread("Книга созидания", new String[]{},
                "Вторая книга: созидание. Три части: 1 основа (позиции и направления), 2 заклинание поставить блок, 3 другие фигуры, что строят и растят. Амулет: возьмите его в левую руку, посох в правую, нарисуйте Inscribe, потом заклинание, потом снова Inscribe, и оно запечатано. ПКМ по амулету выполняет его."),
            new Spread("Часть 1. Основа", new String[]{SELF, "Compass", "Eye Compass", "Alidade", "Construct Vector", "Deconstruct Vector"},
                "Compass даёт вашу позицию, Eye Compass позицию глаз, Alidade направление взгляда. Construct Vector собирает точку из трёх чисел, Deconstruct Vector разбирает её обратно."),
            new Spread("Часть 2. Поставить блок", new String[]{SELF, "One", "Reach", "Place Block"},
                "Те же шаги, что для разрушения, но в конце Place Block: он ставит булыжник в точке, если там свободно. Цена: 3 маны. Дальше точка, больше число перед Reach."),
            new Spread("Часть 3. Ещё созидание", new String[]{"Create Water", "Conjure Light", "Ignite", "Plant Tree", "Raise Pillar", "Golem", "Sparkle", "Clear Sky"},
                "Create Water вода (4 маны), Conjure Light свет (1), Ignite огонь (3), Plant Tree дуб (8), Raise Pillar столб из булыжника (10), Golem железный голем (40), Sparkle искры (1), Clear Sky ясная погода (20, точка не нужна)."),
        },
        {
            new Spread("Книга взрывов", new String[]{},
                "Третья книга: взрывы. Три части: 1 основа (счёт в стеке), 2 заклинание взорвать, 3 другие полезные фигуры. Гримуар хранит 8 своих заклинаний: Shift + ПКМ открывает запись, рисуйте фигуры, выберите ячейку 1-8 и нажмите Save. Обычный ПКМ выполняет ячейку. Pack собирает весь стек в один список, Unpack раскладывает."),
            new Spread("Часть 1. Основа", new String[]{"Two", "Half", "Duplicate", "Swap", "Discard", "Add", "Subtract", "Multiply", "Divide"},
                "Add, Subtract, Multiply и Divide берут два верхних числа. Duplicate копирует верхнее, Swap меняет два верхних, Discard выбрасывает. Two и Half кладут 2 и 0,5. Сила взрыва это просто число в стопке."),
            new Spread("Часть 2. Взорвать", new String[]{SELF, "Two", "Reach", "Two", "Explosion"},
                "Точка в 2 блоках перед глазами, потом сила 2 и фигура Explosion. Цена 8 маны за единицу силы, здесь 16. Сила от 0,5 до 4. Не стойте рядом."),
            new Spread("Часть 3. Про запас", new String[]{"Blink", "Mend", "Renew", "Swiftness", "Lift", "Feather", "Cat's Eye", "Leap", "Dawn"},
                "Blink прыгает на вектор (до 16 блоков). Mend и Renew лечат, Swiftness даёт скорость, Lift левитацию, Feather мягкое падение, Cat's Eye ночное зрение, Leap прыжок. Dawn делает день (30 маны)."),
        },
    };

    private final Spread[] spreads;
    private final String bookTitle;

    private int page = 0;

    public BookScreen(int volume) {
        super(Text.literal("Spellbook"));
        int v = Math.max(0, Math.min(2, volume));
        this.spreads = VOLUMES[v];
        this.bookTitle = TITLES[v];
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    protected void init() {
        addDrawableChild(ButtonWidget.builder(Text.literal("<"), b -> page = Math.max(0, page - 1))
                .dimensions(width / 2 - 52, height - 24, 30, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal(">"), b -> page = Math.min(spreads.length - 1, page + 1))
                .dimensions(width / 2 + 22, height - 24, 30, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Close"), b -> MinecraftClient.getInstance().setScreen(null))
                .dimensions(width - 70, height - 24, 62, 20).build());
    }

    private List<String> wrap(String text, int maxW) {
        List<String> lines = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String word : text.split(" ")) {
            String t = cur.length() == 0 ? word : cur + " " + word;
            if (textRenderer.getWidth(t) <= maxW) {
                cur.setLength(0);
                cur.append(t);
            } else {
                if (cur.length() > 0) lines.add(cur.toString());
                cur.setLength(0);
                cur.append(word);
            }
        }
        if (cur.length() > 0) lines.add(cur.toString());
        return lines;
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);

        int bw = Math.min(width - 12, 380);
        int bh = Math.min(height - 32, 250);
        int bx = (width - bw) / 2, by = 4;
        int mid = bx + bw / 2;
        int top = by + 7, bot = by + bh - 7;
        int lx = bx + 8, lw = mid - 2 - lx;
        int rx = mid + 2, rw = bx + bw - 8 - rx;

        ctx.fill(bx, by, bx + bw, by + bh, 0xFF2B1A3F);
        Draw.frame(ctx, bx, by, bx + bw, by + bh, 0xFFC9A227);
        Draw.frame(ctx, bx + 2, by + 2, bx + bw - 2, by + bh - 2, 0xFF7A5A12);
        ctx.fill(lx, top, lx + lw, bot, 0xFFE8D9B5);
        ctx.fill(rx, top, rx + rw, bot, 0xFFE8D9B5);
        ctx.fill(lx + lw - 5, top, lx + lw, bot, 0xFFD6C397);
        ctx.fill(rx, top, rx + 5, bot, 0xFFD6C397);
        ctx.fill(mid - 2, by + 1, mid + 2, by + bh - 1, 0xFF1B1028);
        Draw.corner(ctx, lx + 3, top + 3, 1, 1, 0xFFB08A1E);
        Draw.corner(ctx, lx + lw - 4, bot - 4, -1, -1, 0xFFB08A1E);
        Draw.corner(ctx, rx + rw - 4, top + 3, -1, 1, 0xFFB08A1E);
        Draw.corner(ctx, rx + 3, bot - 4, 1, -1, 0xFFB08A1E);

        Spread s = spreads[page];
        int ink = 0xFF5B2A86, text = 0xFF3B2A1E, soft = 0xFF8A6D3B;

        if (page == 0) {
            Draw.emblem(ctx, lx + lw / 2, top + 66, 34, ink);
            Draw.emblem(ctx, lx + lw / 2, top + 66, 18, 0xFFB08A1E);
            String t = bookTitle;
            ctx.drawTextWithShadow(textRenderer, t, lx + (lw - textRenderer.getWidth(t)) / 2, top + 116, ink);
            String sub = "Hex Lite";
            ctx.drawTextWithShadow(textRenderer, sub, lx + (lw - textRenderer.getWidth(sub)) / 2, top + 130, soft);
        } else {
            ctx.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(s.title(), lw - 24), lx + 12, top + 8, ink);
            ctx.fill(lx + 12, top + 20, lx + lw - 14, top + 21, 0xFFB08A1E);
            int cell = 40;
            int cols = Math.max(1, (lw - 16) / cell);
            int y0 = top + 26;
            for (int i = 0; i < s.steps().length; i++) {
                String name = s.steps()[i];
                String sig = Patterns.sigOf(name);
                int cx = lx + 10 + (i % cols) * cell + cell / 2;
                int cy = y0 + (i / cols) * 46 + 16;
                Draw.mini(ctx, sig, cx, cy, 5, ink, 0xFF2E8B57, 0xFFB5442A);
                ctx.drawTextWithShadow(textRenderer, String.valueOf(i + 1), cx - cell / 2 + 2, cy - 14, soft);
                String shown = textRenderer.trimToWidth(name, cell - 2);
                ctx.drawTextWithShadow(textRenderer, shown, cx - textRenderer.getWidth(shown) / 2, cy + 14, text);
            }
        }

        String heading = page == 0 ? "Как читать" : "Как это работает";
        ctx.drawTextWithShadow(textRenderer, heading, rx + 12, top + 8, ink);
        ctx.fill(rx + 10, top + 20, rx + rw - 12, top + 21, 0xFFB08A1E);
        int ty = top + 27;
        for (String line : wrap(s.text(), rw - 24)) {
            if (ty > bot - 14) break;
            ctx.drawTextWithShadow(textRenderer, line, rx + 12, ty, text);
            ty += 10;
        }

        ctx.drawTextWithShadow(textRenderer, String.valueOf(page * 2 + 1), lx + lw / 2 - 3, bot - 11, soft);
        ctx.drawTextWithShadow(textRenderer, String.valueOf(page * 2 + 2), rx + rw / 2 - 3, bot - 11, soft);
    }
}
