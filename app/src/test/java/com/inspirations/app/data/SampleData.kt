package com.inspirations.app.data

import com.inspirations.app.util.Dates
import java.time.LocalDate
import java.time.ZoneId

/**
 * 仅用于单元测试的示例数据。所有日期都相对“今天”生成，
 * 应用本体首次启动不再写入任何示例内容。
 */
object SampleData {

    fun generate(today: LocalDate = Dates.today(), themeMode: ThemeMode = ThemeMode.SYSTEM): AppData {
        fun day(offset: Long): LocalDate = today.minusDays(offset)
        fun iso(date: LocalDate): String = Dates.iso(date)
        fun stamp(date: LocalDate, hour: Int = 21, minute: Int = 0): Long =
            date.atTime(hour, minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        val lastYearToday = today.minusYears(1)
        val twoYearsAgoToday = today.minusYears(2)

        fun diary(
            date: LocalDate,
            title: String,
            content: String,
            tags: List<String>,
            hour: Int = 21
        ) = DiaryEntry(
            id = newId(),
            date = iso(date),
            title = title,
            content = content,
            tags = tags,
            createdAt = stamp(date, hour, 20),
            updatedAt = stamp(date, hour, 20)
        )

        val diaries = listOf(
            diary(
                today,
                "开始记录，就是最好的开始",
                "灵感来的时候总是很轻，不写下来，转眼就散了。\n\n给未来的自己留下一块安静的地方：读过的书、看过的电影、完成的小事，还有那些没来由的好心情。",
                listOf("灵感", "日常")
            ),
            diary(
                day(1),
                "冬夜里的热汤面",
                "加班回来的路上，街角的小面馆还亮着灯。一碗热汤面下肚，白天的疲惫好像也被热气带走了。\n\n认真吃饭，也是照顾自己的一种方式。",
                listOf("日常", "美食")
            ),
            diary(
                day(2),
                "把周末还给一本书",
                "关掉提醒，泡一杯茶，把整个下午交给《我与地坛》。读到「园子荒芜但并不衰败」时，忽然觉得很多焦虑都被轻轻放下了。\n\n周末不必总是热闹，安静地读完一章也很好。",
                listOf("阅读", "周末")
            ),
            diary(
                day(4),
                "散步时想到的三件事",
                "第一，重要的不是做了多少，而是留下了什么。\n第二，慢一点，反而更容易看清方向。\n第三，想到的事要马上记下来，比如现在。",
                listOf("散步", "灵感")
            ),
            diary(
                day(7),
                "一周复盘：慢一点也没关系",
                "这周完成了三件一直拖着的事，也允许自己有两天什么都没做。\n\n以前总觉得停下来就是退步，现在慢慢明白，呼吸和节奏同样重要。下周继续，把注意力放在真正重要的事情上。",
                listOf("复盘", "成长")
            ),
            diary(
                day(10),
                "雨天与旧电影",
                "窗外下了一整天的雨，重看了一遍《海上钢琴师》。有些电影第一次看的是故事，第二次看的是自己。\n\n雨声、片尾曲和一杯热可可，构成了完美的周日下午。",
                listOf("电影", "雨天")
            ),
            diary(
                day(15),
                "清晨六点半的城市",
                "难得在闹钟响之前醒来。天刚蒙蒙亮，街道很安静，早餐铺的蒸笼冒着白气。\n\n原来城市醒来之前，有这么温柔的一段空白。以后想多拥有几个这样的清晨。",
                listOf("早起", "城市")
            ),
            diary(
                day(21),
                "给未来的自己写一封信",
                "亲爱的未来的我：\n\n如果你正在经历一段不确定的日子，请记得现在的我也曾害怕，但还是一步一步走过来了。别急着要答案，先把今天过好。",
                listOf("独处", "成长")
            ),
            diary(
                day(30),
                "这个月最喜欢的角落",
                "把书桌挪到了窗边，傍晚会有半小时的阳光正好落在桌角。累的时候抬头看看云，比刷十分钟手机更能恢复力气。",
                listOf("日常", "居家")
            ),
            diary(
                day(45),
                "一次说走就走的短途旅行",
                "临时买了票，去邻市看了一场日落。没有攻略，也没有必须要去的景点，只是沿着河边一直走。\n\n偶尔脱离一下计划，生活就会还你一点惊喜。",
                listOf("旅行", "周末")
            ),
            diary(
                day(68),
                "重新开始跑步",
                "重新穿上跑鞋，沿着公园慢慢跑了三公里。速度不重要，重要的是迈出家门的那一刻。\n\n身体开始发热的时候，脑子里的杂音也安静了下来。",
                listOf("运动", "改变")
            ),
            diary(
                day(95),
                "夏末的晚风",
                "夏末的风已经带了一点凉意。楼下的桂花快要开了，空气里有若隐若现的甜。\n\n一年过得真快，还好有这些小小的瞬间，提醒自己确实认真地生活过。",
                listOf("季节", "散步")
            ),
            diary(
                day(120),
                "搬家后的第一顿晚饭",
                "纸箱还没拆完，先煮了一锅番茄面。新家的第一顿饭很简单，却有种「一切正在重新开始」的踏实感。",
                listOf("居家", "新开始")
            ),
            diary(
                day(170),
                "把手机调成静音的一整天",
                "试着一天不看消息提醒，结果世界并没有因此停转。读完了半本书，还认真做了一顿晚饭。\n\n也许我们需要的不是更多时间，而是更完整的注意力。",
                listOf("专注", "尝试")
            ),
            diary(
                day(240),
                "海边的日出与冰咖啡",
                "为了看日出定了五点的闹钟，结果云层太厚，只看到天边一点点橘色。但清晨的海风很舒服，路边的咖啡摊也已经开门。\n\n计划外的结果，有时也不错。",
                listOf("旅行", "夏天")
            ),
            diary(
                lastYearToday,
                "去年今天：在海边等日落",
                "下午五点坐在礁石上，看太阳一点点沉进海里。浪声很大，心里却很安静。\n\n有些风景不需要拍下来，因为它已经留在身体里了。",
                listOf("旅行", "海边")
            ),
            diary(
                twoYearsAgoToday,
                "两年前的今天：第一次做手冲咖啡",
                "水温没控制好，第一杯有点酸。但看着热水一圈一圈落在咖啡粉上，香气慢慢升起来，忽然理解了「仪式感」这三个字。",
                listOf("咖啡", "第一次")
            )
        )

        fun todo(
            title: String,
            note: String = "",
            due: LocalDate? = null,
            priority: Priority = Priority.MEDIUM,
            done: Boolean = false,
            completed: LocalDate? = null,
            created: LocalDate = today.minusDays(3),
            tags: List<String> = emptyList()
        ) = TodoItem(
            id = newId(),
            title = title,
            note = note,
            dueDate = due?.let { iso(it) },
            priority = priority,
            done = done,
            completedDate = completed?.let { iso(it) },
            createdAt = stamp(created, 9, 0),
            tags = tags
        )

        val todos = listOf(
            todo("整理本月读书笔记", "把《我与地坛》的摘抄归档", done = true, completed = today, created = day(2), tags = listOf("阅读")),
            todo("预约周末的羽毛球场地", done = true, completed = today, priority = Priority.LOW, created = day(1), tags = listOf("运动")),
            todo("给绿植浇水", done = true, completed = day(1), priority = Priority.LOW, created = day(1)),
            todo("给家里打个电话", "问问爸妈最近身体怎么样", done = true, completed = day(2), priority = Priority.HIGH, created = day(3), tags = listOf("家人")),
            todo("把旅行照片整理成相册", done = true, completed = day(5), created = day(12), tags = listOf("生活")),
            todo("完成本周工作周报", "列出三件进展和两个需要协调的问题", due = today, priority = Priority.HIGH, created = day(1), tags = listOf("工作")),
            todo("准备明天的早餐食材", "燕麦、牛奶和香蕉", due = today, created = day(1)),
            todo("续借图书馆的书", "《置身事内》还有一周到期", due = day(-1), created = day(4), tags = listOf("阅读")),
            todo("读完《置身事内》第三章", due = day(-3), priority = Priority.HIGH, created = day(6), tags = listOf("阅读")),
            todo("回复设计稿的修改意见", "标注了配色和字体两处", due = day(1), priority = Priority.HIGH, created = day(4), tags = listOf("工作")),
            todo("整理手机里重复的照片", priority = Priority.LOW, created = day(7)),
            todo("规划下个月的阅读清单", priority = Priority.LOW, created = day(2), tags = listOf("阅读")),
            todo("寄出给朋友的明信片", "路过邮局的时候，别忘了把明信片寄出去。", done = true, completed = lastYearToday, created = lastYearToday.minusDays(2), tags = listOf("朋友"))
        )

        // ---- 计数器与打卡记录 ----
        val waterCheckIns = buildList {
            for (i in 1..364) {
                if ((i * 5 + 2) % 7 < 4) {
                    val date = day(i.toLong())
                    val times = 1 + (i % 3)
                    repeat(times) { k ->
                        add(CounterCheckIn(newId(), iso(date), 1, stamp(date, 8 + k * 3, 10 + k * 7)))
                    }
                }
            }
            repeat(5) { k ->
                add(CounterCheckIn(newId(), iso(today), 1, stamp(today, 8 + k, 15)))
            }
            add(CounterCheckIn(newId(), iso(lastYearToday), 2, stamp(lastYearToday, 10, 0)))
            add(CounterCheckIn(newId(), iso(twoYearsAgoToday), 3, stamp(twoYearsAgoToday, 15, 0)))
        }

        val readingCheckIns = buildList {
            for (i in 1..364) {
                if (i % 4 == 0) {
                    val date = day(i.toLong())
                    add(CounterCheckIn(newId(), iso(date), 10 * (1 + (i % 3)), stamp(date, 22, 10)))
                }
            }
            add(CounterCheckIn(newId(), iso(today), 20, stamp(today, 12, 30)))
            add(CounterCheckIn(newId(), iso(today), 30, stamp(today, 22, 5)))
            add(CounterCheckIn(newId(), iso(lastYearToday), 30, stamp(lastYearToday, 21, 10)))
            add(CounterCheckIn(newId(), iso(twoYearsAgoToday), 20, stamp(twoYearsAgoToday, 20, 40)))
        }

        val fitnessCheckIns = buildList {
            for (i in 1..364) {
                if (i % 3 == 1) {
                    val date = day(i.toLong())
                    add(CounterCheckIn(newId(), iso(date), 1, stamp(date, 19, 20)))
                }
            }
            add(CounterCheckIn(newId(), iso(today), 1, stamp(today, 19, 0)))
            add(CounterCheckIn(newId(), iso(twoYearsAgoToday), 1, stamp(twoYearsAgoToday, 18, 30)))
        }

        val meditateCheckIns = buildList {
            for (i in 1..364) {
                if (i % 5 == 2) {
                    val date = day(i.toLong())
                    add(CounterCheckIn(newId(), iso(date), 5 * (1 + (i % 3)), stamp(date, 7, 15)))
                }
            }
            add(CounterCheckIn(newId(), iso(today), 5, stamp(today, 7, 10)))
            add(CounterCheckIn(newId(), iso(today), 5, stamp(today, 7, 20)))
            add(CounterCheckIn(newId(), iso(twoYearsAgoToday), 15, stamp(twoYearsAgoToday, 7, 30)))
        }

        val counters = listOf(
            CounterItem(
                id = newId(),
                name = "喝水",
                unit = "杯",
                step = 1,
                goal = 500,
                icon = "water",
                colorKey = "mint",
                createdAt = stamp(today.minusDays(365), 8, 0),
                checkIns = waterCheckIns
            ),
            CounterItem(
                id = newId(),
                name = "阅读",
                unit = "页",
                step = 10,
                goal = 3000,
                icon = "book",
                colorKey = "amber",
                createdAt = stamp(today.minusDays(365), 8, 0),
                checkIns = readingCheckIns
            ),
            CounterItem(
                id = newId(),
                name = "健身",
                unit = "次",
                step = 1,
                goal = 150,
                icon = "fitness",
                colorKey = "coral",
                createdAt = stamp(today.minusDays(365), 8, 0),
                checkIns = fitnessCheckIns
            ),
            CounterItem(
                id = newId(),
                name = "冥想",
                unit = "分钟",
                step = 5,
                goal = 1000,
                icon = "meditate",
                colorKey = "lavender",
                createdAt = stamp(today.minusDays(365), 8, 0),
                checkIns = meditateCheckIns
            )
        )

        return AppData(
            format = AppData.FORMAT,
            version = 2,
            themeMode = themeMode,
            diaries = diaries,
            media = emptyList(),
            todos = todos,
            counters = counters
        )
    }
}
