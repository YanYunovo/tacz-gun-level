# TACZ-元素升级（Fabric · tacz_gun_level）

模组显示名 **「TACZ-元素升级」**，仓库 `tacz-gun-level`（GitHub 的仓库名只收 ASCII，中文名只进标题与描述）。
给 TACZ（永恒枪械工坊：零）全部枪械加 1~5 级等级系统，并提供“枪械升级台”“元素合成台”“芯片装配台”
三台机器与各自 GUI：升级台重铸基础属性并解锁 LV3 撕裂弹 / LV5 永恒贯穿，
元素合成台做元素核芯并给枪装元素，芯片装配台给枪装/拆战术芯片。

同一套玩法的 **Forge 版在 `tacz-gun-level-forge` 仓库**（官方 TACZ 只在 Forge 更新，所以两边都要维护）；
那份的 README 记的是移植到 Forge 的平台差异（注册/映射/事件/mixin 装配）。

## 运行环境

| 项目 | 版本 |
| --- | --- |
| Minecraft | 1.20.1 |
| Loader | Fabric（≥0.15.11），需要 Fabric API |
| 前置模组 | TACZ Fabric 1.20.1（开发目标：社区移植版 1.0.2-hotfix3） |
| Java | 17+（编译用本机 JDK20 的 release 17） |

成品：`build/libs/tacz-gun-level-1.22.0.jar`（放进 `.minecraft/mods`，和 Fabric API + TACZ Fabric 版一起用）。
产物文件名跟着 `archives_base_name=tacz-gun-level`，**与仓库名不同是有意的**：`mod_id=tacz_gun_level` 是枪 NBT 的键名
和 assets/data 的命名空间，跟着改名会让已升级的枪掉回 LV1。

## 玩法

1. 合成枪械升级台：铁锭×4 + 工作台×1 + 红石×1（形状见 `data/tacz_gun_level/recipes/`）。
2. 右键升级台 → 左槽放枪械（只接受 TACZ 枪），中槽放材料，右槽出现“重铸后的枪”，取出即完成升级；
   原枪被消耗，材料只扣该等级所需数量（多放的留在槽里）。
3. 升级材料：升级组件 I→II→III→IV 各 1 个，分别用于 LV1→2、LV2→3、LV3→4、LV4→5；
   组件在工作台合成（配方见 `data/tacz_gun_level/recipes/upgrade_component_*.json`，
   颜色顺序为蓝 I、绿 II、紫 III、金 IV）。
4. 枪械等级写进物品 NBT `tacz_gun_level`，随物品持久化；未升级的枪视为 LV1（基准，无加成）。
5. 调试命令（需 OP 权限 2）：`/gunlevel set <1-5>`、`/gunlevel info`。

## 元素改造（元素合成台）

空核芯 + 元素素材 → 元素核芯；元素核芯 + 枪械 → 带该元素的枪。元素只由核芯提供，与等级无关，
写进枪物品 NBT `tacz_gun_level_core`；命中后按七元素（雷/火/水/冰/草/风/岩）触发蒸发、融化、
超载、感电、超导、绽放、燃烧、激化、扩散、结晶等反应（风和岩是纯后手元素，目标干净时不留附着）。
**超导（雷+冰）** 是唯一挂在目标身上的减防反应：本身不掉血，只让目标进入 3 秒超导，
期间它受到的伤害一律穿走 30% 原版护甲（做法是给目标的护甲属性挂 -30% 修正，所以枪械、近战、
爆炸谁都吃得到），重复打超导只刷新时间、不叠第二层。数值在 `superconductSeconds` /
`superconductArmorPierce`。

**冻结（水+冰）** 期间，目标会被半透明冰块外壳覆盖；这是客户端纯视觉效果，
只按目标尺寸绘制外壳，不改变碰撞箱、寻路或 AI，冻结结束后自动消失。

## 战术芯片（芯片装配台）

左组「枪械 + 战术芯片 → 装好芯片的枪」（消耗芯片），右组「枪械 → 少一颗芯片的枪」，
卸下的芯片落在中间卸出槽。槽位看等级：LV3 一颗、LV5 两颗，同款芯片不能重复装；
芯片记录在枪物品 NBT `tacz_gun_level_chips`，枪的说明里只列「已安装芯片：XX」，具体数值看芯片自己的 tooltip。

二十五颗**金芯片**（获取方式见下方「芯片获取链」）：

| 芯片 | 效果 |
| --- | --- |
| 连环暴击 | 暴击率 +2%×等级；暴击后 5 秒内暴击率再 +3%×等级、暴击伤害 +10%×等级，冷却 5 秒 |
| 破甲强攻 | 每发 4%×等级 概率（LV5 = 20%）触发强攻：那一发在武器自带穿甲上**额外**无视 25% 护甲，并且本次最终伤害 ×2 |
| 高能弹匣 | 开火时弹匣余量多于 20 发：基础伤害 +0.25 **点**×等级（和武器面板伤害同一个乘区，所以会再被等级倍率乘一遍），另加 +2.5%×等级的伤害加成。推荐突击步枪、机枪 |
| 极光追击 | **这把枪**累计命中 20 次后的下一次换弹变为特殊换弹：这一匣容量翻倍、射速 +8%×等级（LV5 = +40%），打完这一匣再重新攒 |
| 强击连发 | 每次命中有 6%×等级 概率（LV5 = 30%）追加一次额外攻击，伤害为本次命中**未暴击**口径的 100%，不消耗子弹，同样攒命中、同样触发命中效果 |
| 势如破竹 | 对 10 格内目标造成伤害时开一档 6 秒的加成：暴击率 +2%×等级、**非头部**伤害 +9.6%×等级（LV5 = 暴击 +10%、非头部伤害 +48%），每秒衰减 1/6；期间再命中不会重新给，只有击杀能把档位拉回满值（照样继续衰减） |
| 凝晶召唤 | 触发结晶反应时在射手身前召唤一只**岩元素造物**（泥土皮肤的僵尸）：它会自己走过去打 15 格内的敌对生物，并把 5 格内敌对生物的目标抢到自己身上（嘲讽），同时给 8 格内的玩家抗性提升 —— 枪上装 1 颗芯片是 I、2 颗是 II；被打 3 次就崩解，离最近玩家超过 15 格也会自动消散，它活着的时候不能再召唤第二只 |
| 净化领域 | 装配后绽放反应开出的**苏生领域**持续 +2 秒，并且领域开始记账：把圈内全体玩家的血量变动按绝对值累加（回血和掉血都算，上限 100）。到 20 → 对领域 8 格内全部非玩家单位来一次 10 点固定伤害（只炸这一次）；到 40 → 圈内玩家每次攻击附加 `0.02 × 永恒改装等级 × 当前记录值` 点伤害；到 60 → 圈内玩家免疫负面状态效果（进圈/达标那一刻先清一次，之后新的直接被挡）。**三档都只在领域还开着的时候成立**，领域一到期记录值和档位一起清零。生命恢复的等级按**绽放打了几次**叠（见下方 `Domain.regenLevels`），+2 秒不会把叠层吃掉 |
| 灵风之祝 | **第一颗带主动技能的芯片**，只认风元素枪：手持装了它的风枪时可以二段跳、不吃摔落伤害；按技能键（默认 V，「控制」里能改）开「风的护佑」—— 移速 +30% 持续 10 秒，期间**下一次扩散**把牵引到的目标直接拽到反应目标那一格，冷却 30 秒，冷却走完飘一行「风的护佑已就绪」。一次按键只交给**槽位顺序里第一颗有主动技能的芯片**，它在冷却里就什么都不放 |
| 迅雷之音 | **第二颗带主动技能的芯片**：装备者的射速 +16%，主弹匣容量 −20%（拿容量换射速）；若装备了雷元素核芯，获得主动技能**迅捷闪冲** —— 按技能键（默认 V）向玩家方向冲刺 3 格（走碰撞检测，不能穿墙）并且主弹匣立刻获得 10 发子弹（**可以突破面板上限**），冷却 12 秒，每命中 5 次减少一秒冷却，冷却走完飘一行「迅捷闪冲已就绪」 |
| 愈战愈勇 | 进入战斗后获得 3% 伤害加成，每次攻击命中时获得 0.1% × 永恒改装等级的伤害加成，上限 15% × 永恒改装等级（LV5 = 75%，要 145 次命中才到顶），脱战后 3 秒重置；战斗中玩家周围有战意火焰环，层数越高越明显 |
| 狩猎时刻 | 命中会**标记**敌人（之后打别的敌人不会把标记转移过去），每次打中被标记的敌人记录该次伤害的 10% 并计一次命中；标记期间目标血量跌破记录值就**立刻把记录值当固定伤害结算掉**。命中次数到 15 给 10% 伤害 / 10% 暴击 / 10% 移速（三档都跟着标记走）；到 30 开 3 秒「不消耗弹药 + 射速 +16%」，窗口走完再结算记录伤害并收尾；标记目标有红色猎杀环，15 层变金、30 层红金分层爆发 |
| 烈焰咆哮 | **第三颗带主动技能的芯片**：移动速度 −40%（切走武器后这个减速还要再拖 3 秒，不能靠换枪甩掉代价）；获得 4% × 永恒改装等级的**头部**伤害加成，且造成伤害时若没打中头，有 10% 概率**视为命中头部**（这一发的暴击率每 1% 给该概率 +0.5%，最多靠这种方式 +40%）；装备火元素核芯时获得主动技能**咆哮一击** —— 立刻进行一次换弹，但这一匣只装填 1 发（匣里原有的子弹退回后备弹匣），5 秒内打出这一发则基础伤害改为原本的 400%（火箭筒的爆炸段同步放大），用掉之后要靠这把枪再击杀 3 次或命中头部 5 次才刷新 |
| 爆裂射击 | 射击有 10% 基础概率改为两段 55% 最终伤害；每 5% 射速加成 +1% 概率（此来源封顶 +10%），每次普通爆裂再 +1%（封顶 4%×永恒改装等级）。每段独立计算命中与叠层并 +1 充能；300 充能进入 5 秒过载：必定爆裂，40% 概率再追加第三段，期间不攒充能；过载后失效 4 秒并清空概率层，失效期不触发也不攒。额外段从玩家周围的浮游炮式发射环射出并汇聚到枪械原本命中点，手持该枪常驻显示充能与状态 HUD。充能、概率层、过载与失效按每把枪独立记录，两把都装本芯片也不会共用进度 |
| 极限火力 | 伤害降低 12%、射速提升 20%；装备火核芯时按 V 切换下蹲定点射击，再次按 V 解除，换枪、死亡或离线也会自动解除。定点期间强制蹲下且不能移动，弹匣容量固定 1，打完后直接从背包或弹药盒调用 1 发备弹；爆炸伤害 +30%。每次直击或爆炸伤害命中叠 1 层，射速每层 +0.1%×永恒改装等级、爆炸范围每层 +0.2%×永恒改装等级，两项分别最高 +20% 与 +40%；没打中或离开定点射击时清零 |
| 刺骨冰锥 | 获得 2%×永恒改装等级的伤害加成，此条不要求冰核芯。装备冰核芯后：子弹沿途留下冰雾，冰雾让接触到的敌对目标减速 10%；命中额外叠一层「刺骨寒意」，最多 3 层、每层独立计时；每层造成该次命中最终伤害 25% 的持续伤害，10 秒内结算完毕且不可暴击。目标带 3 层时，下一次该枪械造成的最终伤害 +100%，触发不消耗层数；之后保持 3 层不再叠层，直到一层自然消失并重新补满才会再次触发 |
| 战术目镜 | 命中攒 1 点「分析」（爆头双倍），上限 500。到 100 点 +10% 爆头伤害，到 200 点 +10% 移速，到 300 点可按 V 开「数据倾泻」：每秒消耗 50 点分析，激活全部能力，子弹自动追踪上一个被命中的目标（没有则锁最近敌对生物），命中追踪目标有 0.5%×永恒改装等级的概率不耗弹，每 1% 额外射速再加 0.1%，封顶 20%。再按 V 或切枪/死亡自动解除；激活期间主视角有量子以太风格边框 |

十二颗**蓝芯片**（同一套槽位、同一张装配台，蓝金可以混装；差别只在品级、贴图、稀有度和获取链，
以及数值是**定值**、不乘永恒改装等级）：

| 芯片 | 效果 |
| --- | --- |
| 射速改造 | 提升 5% 射速 |
| 暴击改造 | 提升 5% 暴击率 |
| 伤害改造 | 提升 5% 伤害加成 |
| 弱点改造 | 提升 10% 爆头伤害 |
| 爆伤改造 | 暴击伤害 +10% |
| 换弹改造 | 换弹时间缩短 10% |
| 弹匣扩容 | 弹匣容量提升 10%（与极光翻倍、迅雷减容量同一条链连乘，四舍五入取整） |
| 散布改造 | 散布降低 10% |
| 弹速改造 | 弹速提升 10% |
| 穿甲改造 | 无视 5% 护甲（与武器自带穿甲、破甲强攻的加值相加，封顶 100%） |
| 爆炸改造 | 爆炸伤害提升 10%（只管榴弹/火箭的爆炸段） |
| 穿透改造 | 追加 1 段穿透（与 LV5 永恒贯穿同字段相加） |

蓝芯片 2026-10-24 从五颗扩到十二颗（用户定的七颗：换弹/扩容/散布/弹速 + 穿甲 5%/爆炸/穿透），
挂点全部复用已有乘区：换弹与散布走 `GunReloadTimeMixin`/`GunDataMixin` 的窗口读取
（换弹窗口从这天起带上射手，`LivingEntityReloadMixin#gunlevel$beginWindow`），
扩容挂在 `AttachmentDataUtils` 容量链上，弹速在 `BulletDataMixin#getSpeed`（窗口内）与
子弹构造器（窗口外）互斥补乘，穿甲/爆炸/穿透分别复用破甲强攻的护甲拆分注入点、
`gunlevel$scaleExplosion` 与 LV5 永恒贯穿的 pierce 字段。

六颗**紫芯片**（档次排在金下面、蓝上面：比金常见，数值仍是定值、不乘等级，稀有度走「少见」那档）：

| 芯片 | 效果 |
| --- | --- |
| 抵近射击 | 对 5 格内目标造成伤害增加 15%，暴击伤害增加 10% |
| 凝神打击 | 自身生命值高于 75% 时伤害增加 20% |
| 节奏射击 | 每次命中后获得 1.5% 伤害加成，上限 20% |
| 无坚不摧 | 对 60% 血量以上的目标暴击率提升 20% |
| 勇者无惧 | 受到伤害增加 15%，获得 20% 伤害加成 |
| 灵动步伐 | 护甲值减少 4 点，移动速度增加 20% |

2026-10-24 第二批**十一颗紫芯片**（用户逐条定的，全部沿用「条件成立的定值一档」语言）：

| 芯片 | 效果 |
| --- | --- |
| 背水一战 | 自身生命值低于 30% 时伤害增加 20%（凝神的镜像） |
| 远程打击 | 对 15 格外目标造成伤害增加 15%（抵近的镜像，同一距离判据） |
| 乘胜追击 | 击杀后 5 秒内伤害增加 15%（击杀判定与势如破竹同链，只吃直击） |
| 先发制人 | 进入战斗 5 秒内伤害增加 25%；命中才算进入战斗，连续 5 秒没命中算脱战再进入 |
| 屏息凝神 | 站立不动 3 秒后伤害增加 15%，移动后立即失效（坐标变就算动，转头不算） |
| 精打细算 | 弹匣容量在 30% 以下时伤害增加 20%（打完这发后的余量，阈值=容量×30% 向下取整；出膛定格） |
| 风灵契约 | 装备风元素核芯时免疫摔落伤害（主手持枪，与灵风之祝同一套「风元素 + 芯片」判据） |
| 风灵祝福 | 装备风元素核芯时获得2段跳（主手持枪，判据同上） |
| 不破誓约 | 获得 15% 伤害减免，提高对怪物的嘲讽值（16 格内正把玩家当目标的怪被抢到装备者身上，只抢已有敌意的不开新怪） |
| 硬化护甲 | 获得 4 点护甲值（主手持枪，两端各挂一份修正） |
| 抱团取暖 | 装备者 5 格内每增加一名非装备者玩家，范围内全部玩家伤害增加 8%，上限 24%（多光环取最高不叠加；挂在枪械芯片链外，没升级的枪也吃得到） |

紫芯片的口径说明（都不进 tooltip，tooltip 只用用户原话）：抵近射击的距离按**命中那一刻射手到目标的直线距离**
算，和势如破竹同一个判据，15% 增伤与那 10% 暴伤都受这个条件管；抵近/凝神/节奏都是链上多一档连乘的乘区
（位置紧跟蓝·伤害改造）；无坚不摧**不补掷第二次** —— 出膛那枚暴击骰的点数留在子弹上（`gunlevel$critRoll`），
命中时只对血量高于 60% 的目标把及格线抬到 `critChance + 20%`，所以原本就暴击的那发不会被弄回非暴击。
节奏射击的层数在 `RhythmState`（按射手 UUID，只在服务端）：每发命中叠一层（穿透多个目标只算一层，
强击连发那次额外攻击另算一层），**连续 3 秒没有命中**（`tick` 兜底）或**有一发打在方块上落空**
（`onHitBlock` 里查 `rhythmCounted`）就整条清零；朝天打空那种子弹自己过期的情况不经过 `onHitBlock`，
由 3 秒那条兜住。
勇者无惧是攻防互换：**只认主手**那把装了它的枪（收益本来就属于扣它的那把枪，换枪就该连代价一起换掉）。
受伤放大挂在**护甲与魔咒减免之前** —— Fabric 用 mixin 改 `LivingEntity#damage` 的入参（yarn 里这个方法
就是 mojmap 的 `hurt`），Forge 用 `LivingHurtEvent`：字节码里它紧跟 `isInvulnerableTo`、同样在减免之前
触发，所以两边放大的是同一个量，不会出现两个 loader 数值对不上；代价是厚甲能吸收掉这份加成的一部分。
灵动步伐是反过来的那笔交易（跑得快换护甲），走 `NimbleState`：主手装了它的枪就挂上「移速 MULTIPLY_TOTAL +20%」
与「护甲 ADDITION −4」两个修正，**两端各挂同一对 UUID** —— 移速那端不挂客户端等于没挂（客户端按自己的属性算加速），
护甲那端服务端那份才真参与减伤、客户端那份管 HUD 那排图标，不挂就会出现「图标满甲、实际少吃 4 点」。
和烈焰咆哮不同，这里**不留切枪拖尾**：收益与代价同时给、同时收，切走枪两边一起还原。

蓝芯片的加成挂在和金芯片同一批读取点上（`GunDataMixin` 的射击间隔、子弹 `gunlevel$applyScale` 的那条链）：
暴击率加在同一次掷骰上、暴击伤害加在同一个倍率上，伤害与头部伤害则是链上多一档连乘的乘区
（蓝·伤害改造排在等级倍率与暴击之后，净化领域那串固定点数之前）。

前两颗**要命中了才算触发**：概率在子弹生成时掷（每发一次，穿透到的多个目标共享同一个判定），
但激化窗口、穿甲加成、提示都挂在命中结算上，所以空开枪既不会开窗口也不会飘字。

高能弹匣不掷骰，是常驻条件，判定在子弹生成的那一刻定格（读 `IGun#getCurrentAmmoCount`）。
TACZ 的 `LivingEntityShoot` 先扣弹再异步建子弹实体，读到的已经是减掉这一发后的数量，
所以代码里写 `>= 20` 才等于玩家口径的「开火时弹匣里多于 20 发」。
LV5 的提升率是拿真实弹匣容量与面板伤害算出来的（`python tools/_high_mag.py <tacz jar>`）：
m249 +34.9%、rpk +21.9%、m4a1 +17.6%、m16a4 +15.9%、ak47 +14.6%。
20 发制式弹匣（m16a1 / scar_h / hk_g3 / uzi）在阈值 20 下覆盖率为 0，得装扩容弹匣才吃得到 —— 这是阈值定的代价。
它也没有触发飘字：条件每发都成立，飘字会糊成一片。

极光追击按「不计换弹时间」的口径定档：一个周期 = 攒命中的 `20/命中率` 发普通弹 + 翻倍的 `2N` 发加速弹，
提升率 = `(c+2N)/(c+2N/(1+R)) − 1`。取 `R = 8%×等级`（LV5 = +40% 射速）时逐枪为
m249 +33.7%、rpk +29.6%、ak47/m4a1/m16a4/mp5 +27.3%、ump45 +25.6%、hk_g3/m16a1/scar_h/uzi +23.5%、
sks +16.7%、ai_awp/m95 +10.5%、霰弹与火箭 ≈0（`python tools/_aurora.py <tacz jar> 0.08 20 1.0` 可复算）。
差异全在「加速窗口占整个周期的比例」，弹匣越大越划算；容量翻倍本身只值 4~7 个点，它不加伤害、只是把窗口拉长。
命中按发计（一颗子弹穿透多个目标只攒一次），空开枪不攒；极光匣期间一颗都不攒，所以攒不满第二匣。
**账记在枪 NBT 上**：只有装着这颗芯片的枪打出去的命中才攒，换另一把极光枪不会接到上一把的进度。
攒满那一刻飘的是「极光弹匣已就绪」而不是「XX触发」——它说的是一件能做的事，不是一个已经发生的事。

强击连发的掷骰在**命中结算的那一刻**，所以每穿透到一个目标各掷一次（跟破甲强攻那种「子弹生成时掷一次、
多目标共享」不同）。追加的那一次攻击是把 TACZ 的 `tacAttackEntity` 对同一目标再调一遍：
护甲两段拆分、武器自带穿甲、元素反应、芯片命中效果、给极光追击攒命中全都一样，
而扣弹药不在这条链路上，所以正好就是「不消耗子弹」。
它自己那一次不再掷骰（`gunlevel$barraging` 挡着），也不会把等级/高能弹匣的缩放再乘一遍，所以不会滚成几何级数。
**追加攻击不吃暴击**（2026-10-11 用户定）：传进去的伤害要把这一发实际乘上的暴击倍率除回去
（`gunlevel$critApplied` 在伤害缩放那一步记档），所以描述里的「本次命中的 100%」是**未暴击口径**；
破甲强攻的 ×2 和高能弹匣的加成是这一发本身的性质，照样带进追加那次。
提升率 ≈ 概率 × 追加伤害比例 ÷（1 + 武器暴击率 ×(爆伤倍率−1)）：LV5 面板暴击 20%、爆伤 150% 时是
`0.30 / 1.10` = **+27.3%**（不吃暴击的那一档从 +30% 掉下来了，纯无暴击流的枪仍接近 +30%）。
它不看弹匣大小、不看命中率窗口，所以仍是所有芯片里逐枪数字最齐的一颗。
和极光追击同装时，追加攻击也算一次命中，所以攒满 20 次只要打约 `20 / 1.3 ≈ 15.4` 发。
（另一条代价：给元素反应再喂一次命中，带元素核芯的构建会比上面的数字略高。）

势如破竹的窗口就是那条冷却，所以 `MomentumState` 只记「满值时刻」：结束时刻 = 满值时刻 + 6 秒，
击杀就是把满值时刻改回现在；当前档位按剩余整秒数折算（还剩 4 秒就是 4/6，最后 1 秒仍停在 1/6，到点才归零）。
**档位在这一发子弹生成时定格**（`gunlevel$momentumPower`），不在结算时现读窗口 ——
否则同一发的强击连发递归、以及跨 tick 的多次命中会自己给自己加成。
「非头部」的判定只能抓 `onHitEntity` 的 HEAD：TACZ 在那里就把爆头倍率乘进伤害值再调 `tacAttackEntity`，
到伤害缩放那一步已经看不出来这一发是不是打头，所以 mixin 里额外注入了一个 `gunlevel$catchHeadshot` 记标记。
满值的**面板数字**是 LV5 暴击率 +10%、非头部伤害 +48%（两档相加 58%；非头部那档 2026-10-11 由用户从 26% 改成 48%）。
实际 DPS 提升另算：那 +10% 暴击率要除以已有的期望爆伤（20% 面板 ×1.5 ⇒ 期望 1.10），
只值约 +4.5%；不瞄头时合计 ≈ `1.15/1.10 × 1.48` = **+54.7%**，而爆头命中率越高，+48% 那一档被跳过得越多，
纯点头的构筑基本只剩 +4.5% —— 这颗芯片是「贴脸乱扫」的收益模型，不是「精准爆头」的。
和连环暴击同装时两档暴击率是加在同一次掷骰上的（`chipCritChancePerLevel` 常驻 + 激化 + 势如破竹）。

凝晶召唤是所有芯片里唯一带实体的：`RockConstructEntity` 直接继承原版 `ZombieEntity`，
`initGoals()` 整个重写（不调 `super`，免得带上破门、逛村庄、啃海龟蛋这些僵尸习惯）：
目标选择器只挂 1 号 `RevengeGoal`（谁打它它打谁），行为器挂 `ZombieAttackGoal` + `WanderAroundFarGoal`，
**主动索敌不挂 goal**、由 `tick()` 每 5 tick 自己扫（`seekNearestMonster`，原因见下面的「呆滞」），
所以它**会自己走过去挨打**；`burnsInDaylight()` 返回 false、`canConvertInWater()` 返回 false（站河里不变溺尸），
实体类型再 `makeFireImmune()`，属性表抄僵尸（1.20.1 的属性表不在 `EntityType.Builder` 上，
要另外 `FabricDefaultAttributeRegistry.register`，缺了会当场崩）。
客户端 `RockConstructRenderer` 也只换贴图，模型与骨架全用原版僵尸那套，所以没有新模型文件。
**退场按次数不按血量**（用户口径「被攻击三次后死去」）：`damage()` 整个覆写，数到 3 就 `discard()`，
血量全程不参与，所以给它挂僵尸血量只是为了不出现 0 血实体。
**玩家与环境伤害不计数**：子弹会穿透它、超载/扩散这类范围反应也会打到它，
算进去等于射手一轮输出先把自己的造物打碎，只有「别的生物打的 LivingEntity 攻击」才算一次。
**在场判定按主人记一位**（`SUMMONS: owner UUID → 造物 UUID`）：召唤时拿 UUID 回世界里查，
造物自己每 tick 把映射抢回来，所以区块重载换了实体实例也认得，不需要额外的计时清理。
抗性提升的等级在**召唤那一刻**按枪上芯片数定格并写进实体 NBT（1 颗 = I、2 颗 = II），
之后拆芯片不会改变已经站在那儿的造物。光环每 10 tick 发一次、buff 每次发 3 秒，
所以离开半径后还会残留几秒，不会一顿一顿地闪图标。
**嘲讽走的是原版的寻仇通道**（踩过坑：只调 `setTarget` 没用）：**每 tick** 对半径内的敌对生物
调 `setAttacker(造物)` + `setTarget(造物)`。原因是僵尸/骷髅那些追玩家的 `ActiveTargetGoal` 在目标选择器里
是优先级 2，而 `RevengeGoal` 是优先级 1，且它读的是 `getAttacker()` 和 `getLastAttackedTime()`
（`setAttacker` 一次把这两个都写好），所以借它来**按住**目标。
原先按 5 tick 推一次，实测会给它们的目标选择器留出「覆盖回去」的空档，看起来就是嘲讽没生效，
所以改成每 tick 都推；`setTarget` 只是给史莱姆这类压根没有 `RevengeGoal` 的怪兜底。
几处口径是我定的，实测时留意一下：召唤点会往射手身前找最多 3 格的落脚格
（原先贴在脚底会和玩家碰撞箱重叠，被顶到玩家头上就是「浮空」；放点必须用 `refreshPositionAndAngles`，见下）；嘲讽会**无条件**抢走 5 格内任何敌对生物的目标
（包括正在追别人的怪）；`crystalSummonLeashRadius`（15 格）是**一个数管两件事** ——
它既是主动索敌的最大半径（追出圈就不追了），也是牵绳：离最近玩家超过它就在下一个 10 tick 周期自己消散。
两个口径必须是同一个数，否则会出现「追出去了但还没被收回」的中间态；
量的是**最近玩家**而不是主人 UUID（主人下线或换维度时，造物不至于一直杵在那儿）。
**「生成后呆滞」的真因是碰撞箱没跟着坐标走**（前两次分别归因给 `checkCanNavigate` 判定缓存和
`ActiveTargetGoal` 的视线门槛，改完都还呆，那两条不是主因）：1.20.1 的 `Entity#setPos(x, y, z)` 是**裸 setter**
—— 只写 `pos`/`blockPos`/`chunkPos`，**不重算 `boundingBox`**（会重算的是 `setPosition` / `refreshPosition` /
`refreshPositionAndAngles`）。`EntityType.create` 出来的实体碰撞箱还停在构造时的原点，于是索敌和嘲讽这两处
按 `getBoundingBox()` 展开半径取的扫描框全落在原点那片空地上 —— 探针日志里 `pos` 是正常坐标、
`scan 0/0/0`、`mobsInRange=0`，就是这么定位的。出生点因此改用 `refreshPositionAndAngles(x, y, z, yaw, pitch)`
（内部 = 裸 setter + `refreshPosition()`，后者才 `calculateBoundingBox()` + `setBoundingBox()`）。
`Entity#readNbt` 末尾自己会调一次 `refreshPosition()`，所以区块重载后的造物是正常的，只有刚召唤那一下呆。
（2026-10-12 探针日志复核通过：`bb=` 与 `pos=` 一致，`scan` 能列出 `class_1642(M)`（僵尸），
`target=` 非空且 `path=len2/len3`、`navIdle=false`，造物确实在走。诊断用的 `debugProbe()` 已删除。）
另外两条引擎约束是真的，顺带记着：`ActiveTargetGoal` 用的 `TargetPredicate.createAttackable()` 里
`respectsVisibility=true`（隔墙/转角选不出目标），`MobEntity.tickNewAi()` 又只在
`(serverTicks + entityId) % 2 == 0` 的那一半 tick 里评估 goal 的 `canStart`（另一半只 `tickGoals(false)`，
只喂已经在跑的目标）。所以索敌仍然自己写：每 5 tick 在牵绳半径内取最近的敌对生物，**不看视线**，
`setTarget` 后如果 `getNavigation().isIdle()` 且距离还大于 3 格就补一次 `startMovingTo`
（`ZombieAttackGoal` 自己按 4~10 tick 的节律重算路，中间那些 tick 是空的）。

净化领域是苏生领域（绽放反应）的强化，所以它的状态**全部挂在领域对象上**（`BloomDomain.Domain` 的
`purify/record/lastHealth/cleansed/novaFired`，外加一个不属于芯片的 `regenLevels`）：领域到期整条记录连同三档一起消失，不做全局账本 ——
这是用户口径里「第一条效果为什么是给领域加持续时间」的原因，领域活着才有强化。
记账每 tick 一次：对圈内每个玩家采样血量，取 `|本次 − 上次|` 进账（回血与掉血都算，封顶 100），
**只算持续在圈内那段时间** —— 出圈的人从采样表里删掉，再进来先种一条新基线，免得把出圈期间的变化算进来。
三档的门槛各查各的：20 那档用 `novaFired` 保证整片领域只炸一次；
**触发提示按“领域实例”而不是按“触发次数”给** —— `Domain.hinted` 让一片领域只飘一行小字，
后续绽放续期、跨过 20/40/60 各档都不再重复报，领域到期后下一次绽放重新建一片才重新飘
（用户口径「只有效果消失后再触发才会再跳」）；40 那档的附加伤害是**点数**、
加在 `gunlevel$applyScale` 整条倍率链的末尾（不吃暴击、也不再被等级倍率乘一遍），
强击连发的追加攻击走不到那里；60 那档「新的挡、旧的立刻清」——
达标或进圈那一刻先 `cleanse()` 摘掉身上所有 `StatusEffectCategory.HARMFUL` 效果，
之后新的负面效果由 `LivingEntityDebuffImmunityMixin` 在 `LivingEntity#addStatusEffect(instance, cause)`
这个总入口上直接返回 false 挡掉（单参数重载只是转调它；这版 Fabric API 的 `ServerLivingEntityEvents`
只有伤害/死亡/转化三类事件，没有状态效果事件，工程里也没有 access widener，所以只能注入）。
新星的 10 点固定伤害走 `CombatState.applyFixedDamage` → `indirectMagic`，不吃护甲也不吃无敌帧；
它按字面「全部非玩家单位」扫描，但**打不到自己的岩元素造物** —— 造物的 `damage()` 对玩家来源的攻击直接返回 false，
所以既不掉血也不计入那 3 次上限。

生命恢复的等级握在 `Domain.regenLevels` 上：一次绽放 +1，封顶 `bloomRegenMaxLevel`（3 级），
`grant()` 每 tick 把圈内玩家的恢复写成 `max(身上现有等级, 领域层数)`。
以前是「每人每片领域只照顾一次」，等级靠**领域到期重开**才往上走 —— 这条路太隐蔽，
净化领域的 +2 秒让领域一直不断气，叠层就整个消失了（用户报「怎么绽放都是一级」）。
每 tick 重复 `addStatusEffect` 之所以安全，是 javap 核实过原版同类 buff 合并（`StatusEffectInstance#upgrade`）
对 duration 和 amplifier **都取 max**，两参 `addStatusEffect` 也永远返回 true，
所以既截不短别人给的时长，也压不下别人给的等级。

概率芯片每次触发都会在**经验条上方**飘一行小字（只显示芯片名 + 「触发」，极光追击那一行是「极光弹匣已就绪」），
每有一颗在显示就多占一行、往上叠。
灵风之祝是第一颗要玩家按键的芯片，三件事分开落地：

- **二段跳只做在客户端**（`client/ChipSkillKeys`）：1.20.1 玩家移动由客户端预测、服务端接受客户端上报的位置，
  在服务端给玩家加初速会被下一帧的位置包抹掉。所以客户端直接 `setVelocity(x, 0.42, z)`
  （0.42 就是原版起跳初速，`getJumpVelocity` 是 protected 取不出来，照抄这个数），一段腾空只用一次、落地重置。
- **免摔落在服务端**：mixin `LivingEntity#computeFallDamage(FF)I`（refmap → `method_23329`）在 HEAD 直接返回 0，
  从源头断掉，连伤害源都不会产生。
- **移速 +30% 两端各挂一次**：1.20.1 没有玩家属性的 S2C 同步包，只挂服务端等于没挂（客户端还按自己的属性算加速），
  所以自己发一个 `tacz_gun_level:wind_guard`（就一个 boolean），两端用同一个 UUID 的 `MULTIPLY_TOTAL` 修正。
  不用原版速度效果是因为它一档只有 20%，表达不出 30% 这个数。

技能键走 `KeyBindingHelper`（默认 V，分类 `key.category.tacz_gun_level`，「控制」里可改），客户端只上报「按了键」
（`tacz_gun_level:chip_skill`，工程里第一个 C2S 包），能不能放、放哪一颗由服务端 `WindGuardState.requestSkill` 裁决：
主手必须是风元素枪，且一次按键只交给 `GunChipData.ordered`（**按 NBT 安装顺序，不是 EnumSet 的枚举序**）
里第一颗 `hasActiveSkill()` 的芯片 —— 它在冷却里就什么都不放，不替补去放第二格那颗。
护佑期间的扩散强化在 `CombatState` 的 SWIRL 分支里当场消费：`pullToward` 的距离从 `swirlPullBlocks`
换成「整段跑完」，只留下 `keepGap` 那点不重叠的间距，人就聚到反应目标那一格里了。
冷却走完那一行用的是 `ChipHints` 的第三种文案 `SKILL_READY` → `msg.tacz_gun_level.wind.ready`。

迅雷之音是第二颗主动技能芯片，被动和主动分四段落点：

- **射速 +16% 挂在 `GunDataMixin#getShootInterval`**，和等级、激化、极光匣在同一条乘法链上（`间隔 ÷ 1.16`）。
- **容量 −20% 挂在 `AttachmentDataUtils#getAmmoCountWithAttachment`** —— TACZ 唯一的容量真值。
  `ModernKineticGunScriptAPI#getMaxAmmoCount` 只是给它做的显示包装，挂那里只会改面板数字、不会真的少装；
  极光匣的翻倍与迅雷的 −20% 在同一个注入点里连乘，两者同时装时是 `原容量 × 2 × 0.8`。
- **冲刺只做在客户端**（`client/ThunderDash`，和二段跳同一个原因：客户端预测会抹掉服务端的位置改动）：
  服务端只裁决「能不能冲、冲几格」并补弹，批下来才发 `tacz_gun_level:thunder_dash`。
  客户端沿玩家朝向从满射程往回以 0.25 格试探，直到 `getBlockCollisions(...).iterator().hasNext()` 为 false
  才落位 —— 所以「不能穿墙」是原版碰撞箱试出来的，撞墙时停在墙前那一格而不是被弹回来。
  落位用 `refreshPositionAndAngles`（会重算碰撞箱，见上面凝晶召唤那条坑）并把 `velocityModified` 置真，
  否则服务端按老位置算，下一帧就把人拽回去。
- **补 10 发允许顶破面板上限**：不走「换弹抽弹」那条链路（那会被 `inventoryHasAmmo` 的容量检查卡住），
  服务端直接 `IGun#setCurrentAmmoCount(当前 + 10)` 写进枪 NBT，弹药数由 TACZ 自己同步。
- **命中抵冷却**记在 `ThunderVoiceState` 的按玩家技能槽（`readyAt/hits/announced`）里：
  每满 5 次命中把 `readyAt` 提前 1 秒（封顶不早于当前刻），命中计数挂在子弹的命中结算上。
  因为 `readyAt` 会被命中随机提前，「已就绪」不能在放技能时预约一次就完事，只能**每 tick 遍历在线玩家**补发
  （和 `WindGuardState` 同一条形状，两处的判定都是 `!announced && now >= readyAt`），玩家下线就把槽清掉。
  计时用的是**玩家自己所在维度的游戏刻**，拿主世界时间比对会在下界/末地算错。

愈战愈勇是第三颗「按命中滚层」的芯片，三条口径值得单独记：

- **命中才算进入战斗**（用户 2026-10-17 定）：第一发命中给的是基础那 3%，之后每发再叠一层，
  所以层数公式是 `min(15%×等级, 3% + 0.1%×等级×(命中数−1))` —— 减一就是「第一发只拿基础档」。
- **不需要像势如破竹那样在子弹生成时定格**：势如破竹的窗口会被同一发的强击连发递归、跨 tick 的结算重复读到，
  所以必须把档位冻在生成那一刻；愈战愈勇的层数是在**命中结算末尾**才 +1 的，
  而伤害缩放挂在 `tacAttackEntity` 的 HEAD，读到的天然是「截至上一发」的层数，同一发不会自己给自己叠。
- **按发记账，和极光追击同一条规则**：一颗子弹穿透多个目标只叠一层（`gunlevel$fervorCounted` 挡着），
  但强击连发的额外攻击是一次新的攻击，所以那个标志在递归前和 `auroraCounted` 一起放开，额外那次照叠。
- **爆头那发照吃**：它加的是通用伤害加成，不像势如破竹那样排除头部（那个芯片的口径是「非头部」）。
- **只在进入战斗那一刻飘一行**，之后每叠一层都不飘 —— 连射时每发都飘会把提示糊成一片（高能弹匣同样的理由）。
- 数值口径：LV5 从 3% 叠到 75% 需要 **145 次命中**（约 15 秒不间断连射），LV1 到 15% 需要 121 次；
  而 3 秒没命中就清零，所以它是「一场长战斗里滚起来」的收益，换弹、赶路都会掉回起点。
  起手那 3% 不吃等级，因此低等级枪的第一发相对更划算。

烈焰咆哮是第三颗主动技能芯片，也是第一颗**要动玩家弹药库存**的芯片，几条口径记清楚：

- **咆哮匣 = 容量 1 的特殊弹匣**，不是「往弹匣里塞一发」那么简单：匣里原有的子弹要退回后备弹匣，
  再从后备真实扣 1 发装进去，并且**这一匣的容量在这一状态就是 1**（挂在 `AttachmentDataUtils
  getAmmoCountWithAttachment` 那个唯一真值上，和迅雷之音的 −20% 同一条链，咆哮优先并直接覆盖乘算）。
  容量顶成 1 带来一个白送的好处：TACZ 的换弹起手检查是 `current >= capacity` 就 false，
  所以咆哮匣期间玩家**按 R 换不了弹**，不存在「中途一次普通换弹把特殊弹洗掉」的中间态。
- **技能全程绕开 TACZ 的换弹状态机**（它做不到「只装 1 发、立刻」）：自己扫 `player.getInventory().main`，
  判兼容只用 `IAmmo#isAmmoOfGun` 与 `IAmmoBox#isAmmoBoxOfGun`（弹匣盒按盒内 `getAmmoCount` 算），
  退弹走 `insertStack`、塞不下就 `dropItem` 掉在脚下，扣弹走 `decrement` / `setAmmoCount`。
  弹药物品从 `TimelessAPI.getCommonGunIndex(gunId).getGunData().getAmmoId()` 拿注册 id 反查 ——
  **认不出弹药物品就整个技能不放**，宁可什么都不发生也不能把匣里的子弹凭空吞掉。
- **状态机为什么不会来覆盖我们写的值**：`lambda$reload$0` 只设 `reloadStateType`/`reloadTimestamp`，
  真正 `setCurrentAmmoCount` 在 `tickReloadState` 的 FEEDING→FINISHING 那一跳，而它补弹的量是
  `容量 − 当前`；咆哮匣期间这两个都是 1，需求量算出来就是 0，所以即便玩家在换弹中途按了技能，
  既不会被补满整匣、也不会把我们已经手扣的那 1 发重复扣一遍。
- **「只有这一发吃 400%」是靠出膛那一刻抹标记实现的**：子弹构造里先读枪 NBT 的截止时刻定格
  `gunlevel$roarRound`，服务端紧接着 `endMag`，所以下一发生成时标记已经不在了。
  爆炸段（重武器）不吃 `tacAttackEntity` 那条链，所以 400% 要在构造里单独乘到 `explosionDamage` 字段上，
  否则火箭筒这类「基础伤害改 400%」就只体现在直击那一段。
- **爆头判定只掷一次并记档**（`gunlevel$headHit`）：伤害缩放那一步（`tacAttackEntity` 的 HEAD）掷，
  命中结算那侧要用同一个结果去记「爆头 5 次」的刷新计数，不能各掷各的。
  「每 1% 暴击率 +0.5%」用的是**这一发实际掷骰的总暴击率**（面板 + LV5 + 芯片常驻 + 激化 + 势如破竹），
  封顶只封「靠暴击率挣来的那部分」，初始那 10% 是芯片自带的。
  转化在 `gunlevel$resolveHeadHit` 里做，**答案全局共用**（2026-10-23 口径统一）：势如破竹的「非头部」档
  与蓝·弱点改造也认这发「视为爆头」的弹，见下面的「口径统一审计」。
- **刷新计数按枪记**（用户口径「此武器击杀 3 次」）：`used`/`kills`/`heads` 全在枪物品 NBT 上，
  两把装了这颗芯片的枪各攒各的；命中结算里用 `findGunStack` 按 gunId 再找一次那把枪。
  按发计（强击连发的额外攻击是递归进来的，不重复叠计数），够数那一刻飘「咆哮一击已就绪」。
- **−40% 移速必须两端各挂一次**（和风的护佑同一个原因：1.20.1 玩家移动是客户端预测的，
  原版又不同步玩家属性），走 `tacz_gun_level:roar_speed` 那个 boolean 包，两端同一个 UUID 的
  `MULTIPLY_TOTAL` 修正、配负值。拖尾按玩家记「最后一次拿着这把枪是哪一刻」，
  只要「正拿着」或「刚放下不到 3 秒」就挂着减速。

狩猎时刻是结构最复杂的一颗：一个射手同一时间只有一个标记目标，标记、记录值、命中次数、
爆发窗口全按射手记在 `HuntState` 里（不落枪 NBT —— 它跟着「切枪」这个动作清账，落人身上才对）。
几个关键决定：

- **第一枪只挂标记、不记账**：用户的口径是「命中会标记敌人，命中**被标记的**敌人才记录」，
  所以标记那一发的伤害不进账，命中次数也从 0 起算。
- **标记不转移**：已经有标记之后再打别的敌人，就是普通命中，既不记账也不换目标。
- **三种收尾的结算比例不同**（全是用户定的）：正常收尾（爆发窗口走完）与收割都按 **100%** 记录值结算；
  **切枪**提前收尾只按 **50%**；**脱战**（连续 5 秒没命中，或目标先没了/死了）直接清账、**一分不结算**。
  收割与爆发收尾之后整轮清零（清标记、记录值、次数），下一枪重新开一轮。
- **收割判定有两处**：命中那一刻当场查一次，`HuntState.tick` 里每 tick 再查一次 ——
  后半句是用户特别要求的（爆发窗口里可能只打两三发就把窗口熬完，中间目标还会被队友打掉血）。
  结算走 `CombatState.applyFixedDamage`（`indirect_magic`），所以**不吃护甲、不吃暴击、不占受害者受伤间隔**，
  也不会反过来再触发一遍芯片的命中效果（避免自我循环）。
- **「3 秒不消耗弹药」拦的是 TACZ 自己的开关** `LivingEntityAmmoCheck#consumesAmmoOrNot`（返回 false
  会整段跳过 `reduceAmmo`，和创造模式免扣弹同一条路）。**不要**在 `LivingEntityShoot.shoot` 的 RETURN
  把弹匣数写回去：连发的后续几发是在 `ServerTickEvent → CycleTaskHelper.tick` 里扣的，写回只盖得住第一发；
  闭膛待击还会因此和「膛内有弹」判定错位，拉栓时再扣一发。窗口判定挂在射手上而不是射击窗口的
  ThreadLocal，同样是因为扣弹发生在 CycleTask 的后续帧里。
  （已知边界：闭膛待击/手动枪机的「进膛那一发」是在 `shoot` 里直接 `reduceCurrentAmmoCount` 扣的，
  不受这个开关管，所以那类枪在爆发窗口里每轮仍可能吃掉一发膛弹；实测在意再补拦。）
- **15 层三档加成跟着标记走**：伤害那一档乘在 `applyScale` 的倍率链里（和等级倍率、高能弹匣、
  势如破竹、愈战愈勇同区连乘，不吃暴击）；暴击那一档加在子弹生成时那一次掷骰的总概率上；
  移速那一档仍是两端各挂一次（第三个这样的包了：`hunt_speed`）。
- **被标记目标的特效**用服务端每 10 tick 撒一次 `END_ROD` 粒子（`world.spawnParticles` 自带按追踪
  广播），所以不写渲染器、不加实体属性、也不给目标挂任何 buff（不污染状态效果表）。
  间隔 10 tick 是故意的：每 tick 撒会白刷网络包。

**芯片说明的排版约束**：1.20.1 的 tooltip **完全不换行**（`TooltipComponent` 只有 `getWidth`，没有 `wrapLines`），
一行有多宽就画多宽，超出屏幕的部分直接看不见 —— 所以 lang 里**一行只讲一件事，中文控制在 20 字以内**，
信息多就拆成多行（净化领域现在八行）。**断行只能在原句的标点处切，措辞一个字都不能动**：
这些描述是用户逐字给的（等级全名「永恒改装等级」也要写全），他嫌把「永恒改装等级」简成「等级」
这类顺手改写有 AI 味。要找回改前的原话：`unzip -p backups/<旧jar> assets/tacz_gun_level/lang/zh_cn.json`。
分行之后跑 `python tools/check_chip_lang.py`：它把 `TacticalChipItem` 里每个 `translatable` 的实参按 `LevelConfig`
默认值代进 lang，检查占位符与实参对齐、中英键集一致、渲染后行宽 ≤255px，超一行就 exit 1。
**括号的口径**：我自己加的括号注解（「泥土皮肤的僵尸」那类外形说明）不进描述；**他原话里带的括号要留着** ——
所有主动技能芯片末尾那句「有多个芯片主动技能同时满足使用条件只能触发一个，默认只触发第一格芯片的技能」
就是带括号写（2026-10-12 他要的），一行放不下就在原句逗号处断成两行、括号一头一尾包着。
服务端只发芯片序号 + 文案种类两个 varint（`tacz_gun_level:chip_hint`），文案和位置由客户端 `ChipHud` 决定；
**不能用 action bar** —— 测试假人模组 Dummmmy 的 DPS 读数就是发 overlay 消息（原版画在 `scaledHeight-68` 再 -4），会撞在同一行。
默认第一行落在底部往上 84px（正好在那条读数上方一行），高度是配置项 `chipHintBottomMargin`。
游戏内入口：原版「选项」界面左上角的大类按钮 **「TACZ-元素升级」**（实例里没装 Mod Menu，只能自己挂），
打开 `GunLevelOptionsScreen` 可以开关提示（`chipHintEnabled`）、微调高度，页面上那两行就是实际落点的预览，
改动当场写回 `config/tacz-gun-level.json` 并立刻生效。**预览固定只画两行**（一把枪最多两颗芯片 = 最多两行），
别改成 `Chip.values().length` —— 芯片加到第九、第十颗时那样画就直接顶穿上面那排按钮了。
入口那颗按钮用 `ScreenDrawableChildAccessor`（accessor mixin）调原版 `Screen#addDrawableChild` 挂，
**不要**改回 `Screens.getButtons(screen).add(...)`：那个包装列表按 `drawables` 算追加下标，
而原版「选项」标签页界面的 `drawables` 比 `children` 多一项，点标签就 `IndexOutOfBoundsException` 崩。

## 芯片获取链（金 / 蓝）

品级由 `ChipTier` 一个枚举管三件事：用哪张贴图、归哪个奖池、物品稀有度是什么颜色。
金蓝**完全分池**（随机包与自选包都只在本品级里抽/挑），槽位则共用 —— 一把枪完全可以一金一蓝混装。
目前二十五颗金芯片 + 十二颗蓝芯片 + 十七颗紫芯片；档次是用户定的 **蓝 < 紫 < 金**（稀有度分别是
常见 / 少见 / 稀有）。再加一档只需在 `ChipTier` 里加一项，奖池、贴图、配方、创造页都按品级自动分叉
（`Chip` 的构造参数强制写明品级，不会静默归错池）。

每个品级一条同样的链，只是材料贵贱不同。配方由 `python tools/make_chip_recipes.py` 生成，
它解析 `Chip.java` 与 `ChipTier.java` 的枚举常量，所以**加一颗新芯片或一档品级只要重跑这个脚本**，
随机包/自选池/双向配方会一起跟上：

| 环节 | 金芯片 | 紫芯片 | 蓝芯片 |
| --- | --- | --- |
| 合成随机包 | 四角金锭 + 十字红石 + 中心下界合金（`random_gold_chip.json`） | 四角紫水晶 + 十字红石 + 中心钻石（`random_purple_chip.json`） | 四角青金石 + 十字红石 + 中心铁锭（`random_blue_chip.json`） |
| 开随机包 | 右键消耗 1 个 → 1 颗本品级**随机**芯片 + 1 个对应的破碎芯片。奖池 = 该品级的 `chips()`，金紫蓝三池互不相通 | 同左 | 同左 |
| 分解 | 任意一颗芯片 → 4 个对应的破碎芯片（每颗一条 shapeless 配方，`*_tactical_chip_*_into_broken.json`；文件与物品 ID 均按金、紫、蓝品质前缀命名） | 同左 | 同左 |
| 合成自选包 | 9 个破碎的金芯片 → 1 个金芯片自选包 | 9 个破碎的紫芯片 → 1 个紫芯片自选包 | 9 个破碎的蓝芯片 → 1 个蓝芯片自选包 |
| 自选 | 右键自选包开选择界面，点一格选定那颗芯片，选完自动关界面 | 同左 | 同左 |


**自选为什么不走工作台**：9 个破碎芯片的输入完全相同，挂 9 条同输入配方时合成台只会固定拿其中一条，玩家挑不了
（试过，走不通），所以改成「9 破碎 → 自选包 → 界面里选」。界面是无槽位的自定义容器 `ChipSelectMenu`，
**一个品级注册一个菜单类型**（`chip_select_gold` / `chip_select_blue`）：客户端只拿得到 `ScreenHandlerType`，
把品级编在类型上，界面开起来就知道该摆哪一档，不用为了传一个枚举去碰扩展数据包那套东西。
点一格发一个 C2S 包（全局芯片序号），服务端 `choose()` 校验「当前确实开着这个界面 + 序号合法 +
**这颗芯片属于这个包对应的品级** + 背包里真有对应自选包」才扣 1 给 1，缺一条就是什么都不给；
**容器必须把玩家背包的 27+9 槽一起 `addSlot`** —— 背包数量同步走的就是这个容器的 `sendContentUpdates()`，
不带槽位客户端根本看不到「少一个包、多一颗芯片」。
选择区是**一排 5 格、一页两行（=10 颗），多的靠右边「上页 / 下页」两颗键整页翻**，网格下方标 `1/2页`
（滚轮试过：滑动不明显、也没有落点反馈，2026-10-22 改成按键）。自定义区只留得下两行
（再往下就是背包标题），硬塞第三行会压到背包标题，所以一页就是两行。`layout()` 重摆每格，并把不在这一页的格同时置
`visible=false` + `active=false` —— 1.20.1 的 `ClickableWidget#mouseClicked` 靠这两个字段挡点击，
只藏不置灰的话，摆在面板里那一行点得到却看不见，会误发序号。
翻页键是**原版样式的 `ButtonWidget`**（2026-10-23 换掉自画的「槽框+文字」键：实测这版原版按钮
画的是整串居中文字，24px 放「上页」两字没问题）；只有一页时两颗键都不出现，翻到头的那颗变灰。

随机包与破碎芯片的图标素材是**纯黑底**，抠底管线在 `tools/chip_icon_keying.py`：
只能边界泛洪抠底 + 只对轮廓一圈按亮度铺 alpha（整图按亮度钳位会把芯片本体啃穿），
并且不能只保留最大连通块（破碎芯片周围飞散的碎片是设计的一部分）。
破碎的蓝/紫芯片的外部交付素材 2026-10-23 已入位（仍走同一条抠底管线出 128px 图）；
自选包（金蓝紫都是）借用自己的随机包图标，等专门资源到位再在
`make_chip_texture.py` 的 `economy_models()` 里改指向。

## 深色枪钢面板（2026-10-23 定稿）

三台机器与芯片自选的 GUI 底图换成**自家深色枪钢贴图**（用户从两版样品里选了深色方向）：
`tools/make_gui_textures.py` 生成 `textures/gui/machine_upgrade.png`、`machine_six.png`
（合成台/装配台共用，槽位坐标相同）、`chip_select.png` 三张 256x256 整图，
槽位底框、背包 36 槽、黄铜 +/→ 标记（只有升级台有，六槽机组的间隙放不下）都烘焙在图里，
运行时 `VanillaPanel.draw` 一铺即可。**配色板在 `tools/make_ui_sample.py`**（两份脚本共用），
改色重跑 `make_gui_textures.py` 即可。芯片自选的网格要按实际芯片数动态补框，
从贴图右上角的备用槽格 (200,8) 取（`VanillaPanel.slotFrame`）。
深底上原版 0x404040 深灰文字不可读，所以：`VanillaPanel.TEXT/_DIM/_OK/_BAD` 是浅色档，
四个界面的提示文字全部引用它们；标题与「物品栏」由各 Screen 覆写
`drawForeground`（Forge 是 `renderLabels`）翻成浅色 —— Forge 那边背包标题拿
`Component.translatable("container.inventory")` 而不是读父类字段（该字段在这套映射里不可见）。

## 口径统一审计（2026-10-23）

用户三条「一劳永逸」要求落地后的全局口径，改动全部集中在 `EntityKineticBulletMixin`（Forge 端同步）：

- **爆炸段吃芯片加成**（「火箭筒的爆炸伤害也要纳入加成，要不然太不公平了」）：火箭筒/榴弹的爆炸伤害
  （`explosionDamage` 字段）此前只吃等级倍率与咆哮 400%，现在三个起爆入口（命中实体 `onHitEntity`、
  命中方块 `onHitBlock`、引信到点 `onBulletTick`，1.1.7 的 Forge 端是 `ExplodeUtil.createExplosion`）
  都会先过 `gunlevel$scaleExplosion`：补乘出膛定格的破甲强攻 ×2 与高能弹匣百分比档，
  以及射手侧的蓝·伤害改造、勇者无惧、凝神打击、节奏/愈战愈勇/狩猎的当前层数；
  `explosionScaled` 闸保证一条命只乘一次（三个入口谁先到谁触发，其余直接 return）。
  **不进爆炸段的都有结构性原因**：暴击链与势如破竹非头部档（爆炸没有「打中哪一下/打没打中头」）、
  抵近/无坚不摧（爆炸没有单个命中目标）、高能弹匣点数与净化领域固定点数（点数口径属于直击面板伤害，不随爆炸翻）。
  TACZ 的 `createExplosion` 里伤害与半径是分离参数，缩伤害不会放大爆炸范围。
- **头部口径全局唯一**（「头部伤害加成这个词条要认假爆头，视为爆头的攻击理论上也要正常加成」）：
  `gunlevel$resolveHeadHit` 在伤害缩放开头把「这发算不算打头」定成一个答案
  （真爆头，或烈焰咆哮概率转化，概率仍只在第一次读时掷一次），烈焰咆哮自己的增伤与刷新计数、
  蓝·弱点改造、势如破竹的「非头部」档**全部看它** —— 不再出现一颗芯片两套爆头判定。
  爆炸段仍然不算打头（范围伤害没有部位）。
- **强击连发的追加攻击触发全部命中次数类芯片**（「包括迅雷之音，这本来就是为了加速叠层的」）：
  递归前放开的标志从「极光/愈战愈勇」扩到全组 —— 迅雷之音的命中抵冷却、节奏射击的层数、
  烈焰咆哮的爆头计数（`roarHeadCounted` 按发记，递归前放开、递归内置回，穿透多目标仍只攒一次）。
  击杀类同样补齐：势如破竹的击杀拉满不再挑内外（补刀把人打死照样把窗口拉回满值）；
  烈焰咆哮的击杀改按**目标去重**（`killCountedFor`）—— 直击与追加打的是同一个目标，死一次只算一次，
  追加补刀另一个目标的那一刀照样记。

## 等级加成

LV1 为出厂基准，之后每升一级叠加一次（全部走子弹/枪械字段，不修改任何枪械模型）：

| 项目 | 每级 | 说明 |
| --- | --- | --- |
| 伤害 | +10% | 直接缩放子弹 `damageAmount` |
| 弹速 | +5% | 缩放子弹 `speed` |
| 射速 | +8% | 缩短 `GunData.getShootInterval` |
| 散布 | −10% | 缩放 `GunData.getInaccuracy` |
| 换弹 | −5% | 缩放 `GunReloadTime` 空仓/战术换弹 |

LV3 撕裂弹：命中造成流血，且不占用目标的受伤间隔（不会把后续命中挡在无敌帧外）。
LV5 永恒贯穿：额外 2 段穿透、弹道变曳光弹、武器面板暴击率 +15%（暴击时飘灵魂火粒子）。

## 配置

首次启动生成 `config/tacz-gun-level.json`，字段与上表一一对应
（`damageBonusPerLevel` / `speedBonusPerLevel` / `fireRateBonusPerLevel` /
`dispersionBonusPerLevel` / `reloadBonusPerLevel` / `maxLevel` / `lv3Effect` / `lv5Effect`，
效果开关 1=开、0=关），芯片相关数值同样是配置项
（`chipSlotLevel` / `chipSecondSlotLevel` / `chipCritChancePerLevel` /
`chipEmpoweredSeconds` / `chipEmpoweredChancePerLevel` / `chipEmpoweredDamagePerLevel` /
`chipEmpoweredCooldownSeconds` / `chipArmorPierceChancePerLevel` / `chipArmorPierceMultiplier` /
`chipArmorPierceBonus` / `chipHighMagAmmo` / `chipHighMagDamagePerLevel` / `chipHighMagBonusPerLevel` /
`chipAuroraHits` / `chipAuroraRatePerLevel` / `chipAuroraMagMultiplier` /
`chipBarrageChancePerLevel` / `chipBarrageDamageRatio` /
`chipMomentumRange` / `chipMomentumSeconds` / `chipMomentumCritChancePerLevel` /
`chipMomentumDamagePerLevel` /
`crystalSummonTauntRadius` / `crystalSummonBuffRadius` / `crystalSummonHits` /
`crystalSummonBuffSeconds` / `crystalSummonLeashRadius` /
`chipPurifyExtraSeconds` / `chipPurifyRecordCap` / `chipPurifyNovaAt` / `chipPurifyNovaRadius` /
`chipPurifyNovaDamage` / `chipPurifyBonusAt` / `chipPurifyDamagePerRecord` / `chipPurifyCleanseAt` /
`chipWindGuardSpeed` / `chipWindGuardSeconds` / `chipWindGuardCooldownSeconds` /
`chipThunderRate` / `chipThunderMagPenalty` / `chipThunderDashBlocks` / `chipThunderDashAmmo` /
`chipThunderCooldownSeconds` / `chipThunderHitsPerSecond` /
`chipFervorBase` / `chipFervorPerHit` / `chipFervorCapPerLevel` / `chipFervorResetSeconds` /
`chipRoarSpeedPenalty` / `chipRoarLingeringSeconds` / `chipRoarHeadDamagePerLevel` /
`chipRoarFakeHeadChance` / `chipRoarFakeHeadPerCrit` / `chipRoarFakeHeadBonusCap` /
`chipRoarMagAmmo` / `chipRoarDamageMultiplier` / `chipRoarEmpowerSeconds` /
`chipRoarKillsToRefresh` / `chipRoarHeadshotsToRefresh` /
`chipHuntRecordRatio` / `chipHuntSwapRatio` / `chipHuntTimeoutSeconds` /
`chipHuntBonusStacks` / `chipHuntBonusDamage` / `chipHuntBonusCrit` / `chipHuntBonusSpeed` /
`chipHuntBurstStacks` / `chipHuntBurstSeconds` / `chipHuntBurstFireRate` /
`chipBlueFireRate` / `chipBlueCrit` / `chipBlueDamage` / `chipBlueHeadDamage` / `chipBlueCritDamage` /
`chipBlueReload` / `chipBlueMagSize` / `chipBlueSpread` / `chipBlueBulletSpeed` /
`chipBlueArmorPierce` / `chipBlueExplosion` / `chipBluePierce`（十二颗蓝芯片的定值，不乘等级）/
`chipPurpleCloseRange` / `chipPurpleCloseDamage` / `chipPurpleCloseCritDamage` /
`chipPurpleFocusHealthRatio` / `chipPurpleFocusDamage` /
`chipPurpleRhythmPerHit` / `chipPurpleRhythmCap` / `chipPurpleRhythmResetSeconds` /
`chipPurpleUnstoppableHealthRatio` / `chipPurpleUnstoppableCrit` /
`chipPurpleFearlessDamage` / `chipPurpleFearlessDamageTaken` /
`chipPurpleNimbleSpeed` / `chipPurpleNimbleArmorPenalty`（六颗紫芯片的定值，同样不乘等级），
tooltip 里的数字直接由这些字段算出。缺字段会自动补默认值；改完重启生效。

## 实现要点

- 子弹：`EntityKineticBulletMixin` 在构造尾部读等级并改字段（该 jar 里字段确为
  `damageAmount` / `speed` / `pierce` / `hasIgnite` / `isTracerAmmo`，`tacAttackEntity` 为私有真名方法）。
- 伤害缩放走 `@ModifyVariable(HEAD, argsOnly)`；破甲强攻走 `@ModifyVariable(STORE, index=5)`
  在 `tacAttackEntity` 里那个穿甲比例上**加一档** —— TACZ 把一次命中拆成「吃护甲 damage*(1-r)」和
  「无视护甲 damage*r」两段，改 r 就是改穿甲，这样 @At 不涉及 MC 符号，不依赖 refmap。
  用加值 `min(1, r + 0.25)` 而不是顶成 1：武器自己就带 `armor_ignore`（默认包 23 把枪从 glock/aa12/rpg7
  的 0 到 m95 的 0.75），顶满等于给零穿甲的小口径枪翻倍、又让 hk_g3/ai_awp/m95 完全吃不到加成。
  ×2 的增伤乘在 HEAD 那段整份 damage 上，所以两段都吃得到（穿甲与增伤同时生效，不再看弹药本身穿不穿甲）。
- 高能弹匣的两段加成都在 `gunlevel$applyScale` 里：点数先加进伤害（所以和面板伤害同区、会被 `damageScale` 乘一遍），
  伤害加成乘在暴击之后（`base = damage + 0.25×等级` → `×damageScale` → `×crit` → `×(1 + 2.5%×等级)`）。
  重武器的爆炸段不走 `tacAttackEntity`，百分比档在起爆时由 `gunlevel$scaleExplosion` 补乘
  （点数不进爆炸段，口径见下面的「口径统一审计」）。
- 极光追击：命中账记在**枪物品 NBT** 上（`GunAuroraData`，键 `tacz_gun_level_aurora_hits`，
  按枪累计；`AuroraState#onHit` 只认装着这颗芯片的那把枪，换枪不会接到别的枪的进度）。
  「这一匣是不是极光匣」同样记在枪 NBT 上（键 `tacz_gun_level_aurora_mag`），所以状态跟着弹匣走：换枪不会把加速带到别的枪上，
  也不会因为计时器到点而在一匣没打完时提前掉加成、重新开始攒命中。
  射手身上的 `aurora` 效果只是给客户端预测用的影子（时长恒为 `StatusEffectInstance.INFINITE`，
  每次服务端 `shoot` 起手时 `AuroraState.syncCarrier` 按手上的枪对齐），客户端读不到可靠的枪 NBT（弹药由 TACZ 自己同步）。
  命中是否记账看**子弹生成时**那把枪的标记（`EntityKineticBulletMixin#gunlevel$auroraMag`），
  因为命中落地的时刻玩家可能已经换枪了。
  射速在 `GunDataMixin#getShootInterval` 里按 `1/(1+8%×等级)` 折算成间隔；
  容量翻倍挂在 `LivingEntityReloadMixin` 的 `@ModifyVariable(tickReloadState, STORE, index=13)` 上，
  那是 TACZ 唯一的「这一匣装满应该是多少发」，所以**换弹起手的库存检查仍按原容量算**，
  弹药不够时按实际抽到的数量封顶，不会因为凑不齐两倍而换不了弹。
  结算点挂在 `lambda$reload$0` 的 TAIL：那个 lambda 里有「正在换弹/射击冷却/弹药不够」好几处提前 return，
  挂开头会把就绪白白消耗掉。那里也是极光匣唯一的结束点 —— 任何一次换弹起手都先把标记抹掉，
  攒满就绪的那次再重新打上，于是翻倍精确地只跟着那一次换弹，之后的普通换弹立刻回到原容量。
  副作用：极光匣装满后弹匣里的发数会高于面板容量（30 发的枪装到 60），而 TACZ 的 `inventoryHasAmmo`
  开头就是 `current >= capacity` 直接 false，所以匣内还剩多于原容量时按换弹不会起手，
  要打回原容量以下才能换下一匣 —— 不会出现「需求为负、拿负数去库存抽弹」的未定义行为。
- 强击连发：`EntityKineticBulletMixin` 里 `@Shadow(remap = false) tacAttackEntity(Entity, float)` 再自调一次。
  那个私有方法在每次 `Entity#damage` 之前都会把 `target.timeUntilRegen = 0`，所以追加的那一发
  不会被原版的受伤间隔/`lastDamageTaken` 累积规则吃掉（1.20.1 的 `LivingEntity#damage`：
  `timeUntilRegen > 10` 且不 bypass cooldown 时，只结算超出上一击的部分）—— 这条是递归真能落地的前提。
  TACZ 的 `tacz:bullet` / `tacz:bullet_ignore_armor` 伤害类型都没有 `bypasses_cooldown`，
  所以只能靠它自己清零，不能指望伤害类型。描述符里的 MC 类型（`Entity`）由 loom 在 `remapJar` 时按 refmap 改写。
  递归前要动两个标志：`gunlevel$critApplied` 除暴击（见上），以及把 `gunlevel$auroraCounted` **放开**——
  那个标志管的是「一颗子弹穿透多个目标只攒一次极光命中」，而额外攻击是一次新的攻击、该攒；
  递归内部会重新把它置回 true，所以同一发子弹后续的穿透目标仍然不重复攒。
- 射速/散布/换弹：`LivingEntityShootMixin`、`LivingEntityReloadMixin` 开“射击窗口”ThreadLocal，
  `GunDataMixin`、`GunReloadTimeMixin` 在窗口内缩放返回值，避免影响其他玩家/UI 读取。
- 机器方块的手感：三台都是 `strength(3.0F)` 且**不带** `requiresTool()`（带了就空手破坏不掉东西），
  挖掘/放置/破坏声音走 `.sounds(BlockSoundGroup.WOOD)`（= 橡木木板那一组），
  破坏粒子由块模型的 `particle` 决定，生成器里 `PARTICLE` 常量统一指 `minecraft:block/oak_planks`
  （用自家深色金属贴图打出来的碎屑像墨块）；掉落走 `data/<ns>/loot_tables/blocks/<name>.json`，只掉本体。
- 机器模型：贴图与模型源件放在 `tools/machine_assets/`，改完跑 `python tools/make_machine_models.py`
  装进资源目录（每台 1x1 方块、带 facing 朝向、`seal_base` 撑满底座防透视）；
  没有游戏也想目视几何/朝向/贴图时跑 `python tools/preview_machine_models.py`，
  它按 JSON 逐像素光线投射（命中面反查 MC 的 uv 规则取真实贴图、按原版四面亮度着色），
  出 `tools/machine_assets/_preview_<name>.png`，四视角横排。
  2026-10-11 换上的「高精度版」升级台/芯片台美术由外部交付在 `tools/delivered_assets/`
  （命名空间 `eternal_gunsmith`，含 OBJ/MTL/64x64 贴图/成品 JSON），只取它的 models/textures
  塞进 `tools/machine_assets/` 走同一个生成器，旧版源件备份在 `tools/machine_assets/v1/`；
  新模型 91/90 个 cuboid、y 顶到 19/20（旧版 14/15），拱形支架探进上方一格，
  而 `getOutlineShape` 仍是 0~15，所以点拱顶不会开 GUI。
- 升级组件与芯片图标同理见 `tools/make_component_textures.py`、`tools/make_chip_texture.py`。
- 岩元素造物的皮肤是程序生成的泥土噪点（`python tools/make_rock_construct_texture.py`）：
  僵尸模型用玩家那套 64x32 UV，整张必须填满不留 alpha（透明区域会变成看不见的手和腿），
  所以它看着是一只结实的泥土僵尸，头/身的第二层也被泥土盖住。
- 核芯图标：绿幕渲染图放在 `tools/core_assets/`（`element_core_fire_source.png` 是七色共用的基准，
  `empty_core_source.png` 是空核芯），改完跑 `python tools/make_core_textures.py --preview`，
  七种元素只转「等离子色相窗口」内的像素，金色卡扣/灰金属/白闪电芯/紫色指示灯保持原样，
  出图 128；对照图 `tools/core_assets/_preview.png` 用来检查有没有把五金染错色。
  素材里的核芯几乎横躺（长轴只抬 12°），而 `item/generated` 是把整张贴图铺进 16x16 的方形 quad，
  所以不做处理时本体只占画面一半高、第一人称手持看着像被压扁——脚本里 `ROTATE_DEG = -33` 先把本体
  转成斜置再裁边补方。岩走棕色（色相 16、饱和度收到 0.62）而不是琥珀金；
  试过「整图褪色压暗」把金扣和黄电弧一起收，那个最像泥但用户说太暗，所以只动等离子、亮度跟其他六色齐平。

## 构建

```bash
# 依赖已在 ~/.gradle 缓存里，离线即可
./gradlew.bat build --offline
```

产物 `build/libs/tacz-gun-level-1.21.0.jar`。前置 TACZ 的 jar 放在 `libs/`，`build.gradle` 里是
`modImplementation files('libs/tacz-fabric-1.20.1-1.0.2.jar')`，**这个 jar 不提交进仓库**（第三方产物、体积也大），
各人自己把下到的 TACZ Fabric 版按同名放进去。

编译期 `EntityKineticBulletMixin` 的 4 条 “Unable to locate obfuscation mapping for @Shadow field”
是正常提示：被影子字段属于 TACZ 自身，运行时保持原名，无需 refmap 条目。
