package com.diu.reader.data

import com.diu.reader.model.BookChapter
import com.diu.reader.model.BookContent
import com.diu.reader.model.BookMeta
import com.diu.reader.model.BookSourceType

object BuiltInStories {

    data class SeedBook(
        val meta: BookMeta,
        val content: BookContent
    )

    fun all(nowMillis: Long = System.currentTimeMillis()): List<SeedBook> {
        val raw = listOf(
            storyNightRain(),
            storyLateTrain(),
            storyMidnightBookshop(),
            storySlowClouds(),
            storyLanternGarden()
        )
        return raw.mapIndexed { idx, spec ->
            val chapters = spec.chapters.mapIndexed { cIdx, ch ->
                BookChapter(index = cIdx, title = ch.first, paragraphs = ch.second)
            }
            val words = chapters.sumOf { ch ->
                ch.paragraphs.sumOf { countWords(it) }
            }
            val meta = BookMeta(
                id = spec.id,
                title = spec.title,
                author = spec.author,
                subtitle = spec.subtitle,
                sourceType = BookSourceType.BUILT_IN,
                chapterCount = chapters.size,
                wordCount = words,
                addedAtMillis = nowMillis - (raw.size - idx) * 1000L
            )
            SeedBook(
                meta = meta,
                content = BookContent(bookId = spec.id, chapters = chapters)
            )
        }
    }

    private fun countWords(text: String): Int =
        text.trim().split(Regex("\\s+")).count { it.isNotBlank() }

    private data class StoryDraft(
        val id: String,
        val title: String,
        val author: String,
        val subtitle: String,
        val chapters: List<Pair<String, List<String>>>
    )

    private fun storyNightRain() = StoryDraft(
        id = "builtin_night_rain",
        title = "Mưa Đêm Trên Mái Tôn Cũ",
        author = "Tản văn Dịu",
        subtitle = "Âm thanh đều đặn của cơn mưa nhỏ và sự thả lỏng cuối ngày",
        chapters = listOf(
            "Phần 1 · Khi phố bắt đầu lắng xuống" to listOf(
                "Khoảng hơn mười giờ đêm, con hẻm nhỏ mới thật sự thở phào sau một ngày dài đầy tiếng xe và những cuộc vội vã không tên. Ánh đèn vàng từ cây cột điện ngoài góc tường hắt một vệt sáng mỏng qua khe cửa sổ, đủ để nhận ra bóng của vài tán lá bàng khẽ đung đưa theo gió.",
                "Mưa đến không ồn ào. Đầu tiên chỉ là vài hạt rơi thăm dò lên mái tôn cũ, tách, rồi tách, cách nhau đủ lâu để người nằm trong phòng có thể đếm từng nhịp thở của chính mình. Sau vài phút, những hạt thưa ấy nối lại thành một tấm màn âm thanh đều đặn, ấm áp và trầm xuống như ai đó đang khẽ vỗ nhẹ lên vai.",
                "Có một điều kỳ lạ ở tiếng mưa đêm: nó không đòi hỏi ta phải lắng nghe, cũng không bắt ta phải trả lời bất cứ câu hỏi nào. Mọi việc chưa làm xong của ngày hôm nay, những bài vở còn dang dở, hay những suy nghĩ cứ quay vòng trong đầu suốt buổi tối bỗng nhiên thu nhỏ lại, lùi ra phía sau bức tường ẩm mùi đất.",
                "Bạn không cần phải giải quyết ngày mai ngay lúc này. Ngày mai có thời gian của ngày mai, còn đêm nay chỉ có chiếc chăn mềm, một chiếc gối mát và tiếng nước chảy hiền hòa dọc theo máng xối."
            ),
            "Phần 2 · Hơi ấm trong gian phòng tối" to listOf(
                "Khi đèn chính đã tắt, căn phòng trở về đúng kích thước dịu dàng nhất của nó. Từng đồ vật quen thuộc nằm yên vị ở chỗ cũ: chiếc bàn học, chồng sách xếp ngay ngắn, ly nước lọc đặt gần tầm tay. Không có gì di chuyển gấp gáp, không có màn hình nào réo gọi.",
                "Hãy thử để hai vai hạ xuống một chút khỏi tai. Thường thì cả ngày dài chúng ta vô thức gồng cổ và hàm mà chẳng hề hay biết. Khi bạn thở ra chậm hơn lúc hít vào một nhịp, phần lưng chạm xuống nệm như nặng thêm một chút, êm hơn một chút.",
                "Ngoài hiên, mưa vẫn giữ nguyên tiết tấu đều đặn ấy. Một giọt rơi xuống tán lá, trượt nhẹ rồi hòa vào mặt đất tối màu. Đôi mắt bạn đọc qua từng dòng chữ chậm rãi, không cần cố nhớ từng câu, chỉ để ánh chữ ấm áp trôi qua như dòng suối nhỏ.",
                "Nếu mí mắt bắt đầu nặng xuống, cứ để chúng khép lại tự nhiên. Cơn mưa sẽ tiếp tục canh giấc cho cả con phố cho tới khi bầu trời phía đông chuyển sang màu xanh lam rất nhạt của buổi sớm."
            )
        )
    )

    private fun storyLateTrain() = StoryDraft(
        id = "builtin_late_train",
        title = "Chuyến Tàu Muộn Qua Thung Lũng Sương",
        author = "Truyện ngắn Dịu",
        subtitle = "Nhịp bánh tàu đều đặn đưa hành khách đi qua rừng thông yên tĩnh",
        chapters = listOf(
            "Chương 1 · Sân ga vắng gió" to listOf(
                "Chuyến tàu số mười hai khởi hành lúc sương đêm bắt đầu phủ lên hai dãy đèn vàng dọc sân ga. Toa tàu gỗ cũ ấm mùi trà gừng và giấy sách. Hành khách trên chuyến này chẳng mấy ai trò chuyện lớn tiếng; mỗi người chọn cho mình một ô cửa sổ, quấn gọn chiếc áo len rồi tựa đầu vào thành ghế êm.",
                "Tiếng còi tàu vang lên trầm và xa, không chói gắt, giống như lời chào dịu dàng gửi lại phố thị phía sau. Bánh sắt lăn chậm vòng đầu tiên, rồi vòng thứ hai, tạo thành nhịp điệu quen thuộc: kịch-tắc, kịch-tắc, đều như tiếng đồng hồ quả lắc trong nhà ông nội.",
                "Qua ô kính hơi mờ sương, những ánh đèn nhà dân thưa dần rồi nhường chỗ cho triền đồi tối sẫm. Dưới ánh trăng non mảnh như nét bút chì, từng hàng thông đứng lặng lẽ nối tiếp nhau kéo dài về phía thung lũng."
            ),
            "Chương 2 · Nhịp đung đưa của bóng đêm" to listOf(
                "Người soát vé đi ngang qua hành lang bằng những bước chân rất khẽ, tay cầm chiếc đèn bão ánh cam ấm. Ông gật đầu mỉm cười với cô bé ngồi ghế cuối đang ôm một cuốn sổ dày, rồi nhẹ nhàng hạ bớt độ sáng của bóng đèn trần trong toa xuống còn một quầng sáng mờ như ánh nến.",
                "Con tàu chạy dọc theo bờ sông phẳng lặng. Mặt nước phản chiếu dải sương trắng bồng bềnh trôi sát triền cỏ. Gió lùa nhẹ qua khe cửa thông gió mang theo mùi lá thông ẩm và hương đất đêm mát rượi.",
                "Mỗi lần tàu đi qua một nhịp cầu đá nhỏ, tiếng bánh xe lại trầm xuống vài giây rồi trở về âm hưởng du dương cũ. Nhịp rung dịu nhẹ lan từ sàn gỗ lên ghế ngồi, khiến đôi bàn tay đặt trên đùi dần buông lơi hoàn toàn.",
                "Không ai phải lo chuyện xuống trạm sớm. Con tàu đêm luôn chạy đủ chậm, đủ êm, để bất cứ ai mệt mỏi cũng có thể yên tâm nhắm mắt, phó mặc đường ray phía trước cho bầu trời đầy sao dẫn lối."
            )
        )
    )

    private fun storyMidnightBookshop() = StoryDraft(
        id = "builtin_midnight_bookshop",
        title = "Hiệu Sách Không Đóng Cửa Cuối Ngõ",
        author = "Truyện ngắn Dịu",
        subtitle = "Ánh đèn vàng hổ phách, mùi giấy cũ và những cuốn sách đọc dở",
        chapters = listOf(
            "Chương 1 · Chiếc chuông gió không kêu to" to listOf(
                "Ở cuối một con ngõ lát gạch cũ, nơi bóng cây xà cừ phủ kín cả khoảng trời nhỏ, có một hiệu sách chỉ mở đèn sau chín giờ tối. Tấm biển gỗ treo trước cửa đã ngả màu nâu mật ong, khắc vỏn vẹn hai chữ: Đọc Chậm.",
                "Cánh cửa kính đẩy vào không phát ra tiếng chuông leng keng ồn ã mà chỉ khẽ chạm vào một chùm hạt gỗ, tạo nên tiếng lách cách khô và ấm. Bên trong là những kệ gỗ cao sát trần, xếp đầy những cuốn tiểu thuyết gáy vải, tập thơ mỏng và những quyển sổ tay viết về mây trời, cây cỏ.",
                "Ông chủ hiệu sách là một bác lớn tuổi đeo kính gọng tròn, luôn ngồi sau quầy pha một ấm trà hoa cúc không đường. Khách ghé vào đây phần lớn là những người khó ngủ: sinh viên vừa học xong ca muộn, bác tài xế nghỉ giữa ca, hay những người chỉ đơn giản muốn tìm một góc yên ắng tránh xa ánh sáng xanh chói mắt."
            ),
            "Chương 2 · Kệ sách dành riêng cho giấc ngủ" to listOf(
                "Trong góc sâu nhất của hiệu sách có một chiếc ghế bành bọc vải lanh màu cát và một kệ gỗ thấp ghi dòng chữ nhỏ: Sách không có cao trào. Những cuốn sách trên kệ này không có nút thắt gay cấn, không có cuộc rượt đuổi nào khiến tim đập nhanh.",
                "Có cuốn chỉ miêu tả tỉ mỉ cách một người thợ mộc bào từng thanh gỗ tuyết tùng qua bốn mùa. Cuốn khác lại kể về hành trình của một đám mây bay từ biển vào đất liền, ghé qua từng cánh đồng lúa đang trổ bông rồi tan thành sương sớm.",
                "Bác chủ tiệm từng bảo: Đôi khi đầu óc mình khó ngủ không phải vì thiếu mệt, mà vì chưa kịp tin rằng ngày hôm nay đã an toàn khép lại. Một câu chuyện hiền lành giống như chiếc cầu gỗ bắc qua dòng suy nghĩ đang chảy xiết, giúp tâm trí bước sang bờ bên kia một cách nhẹ tênh.",
                "Khi khách bắt đầu gật gù trên trang sách thứ năm, bác sẽ lặng lẽ đặt một chiếc đánh dấu trang bằng lá khô vào đúng dòng họ đang đọc, rồi vặn nhỏ ngọn đèn bàn xuống thêm một nấc nữa."
            )
        )
    )

    private fun storySlowClouds() = StoryDraft(
        id = "builtin_slow_clouds",
        title = "Ghi Chép Về Những Đám Mây Chậm",
        author = "Tản văn thiền ngủ",
        subtitle = "Hạ nhịp suy nghĩ, thả lỏng cơ thể theo nhịp thở êm đềm",
        chapters = listOf(
            "Phần 1 · Quan sát mà không giữ lại" to listOf(
                "Nếu tâm trí bạn lúc nửa đêm giống như một bầu trời đang có nhiều đám mây kéo ngang qua, hãy nhớ rằng bạn không phải là những đám mây đó. Bạn là khoảng trời rộng và tối màu đứng yên phía sau.",
                "Một ý nghĩ xuất hiện: Sáng mai phải dậy sớm. Thay vì đuổi theo nó hay lo lắng xem mình còn ngủ được mấy tiếng nữa, bạn chỉ cần gật đầu nhận ra nó như nhìn một đám mây trắng trôi ngang qua cửa sổ. Không kéo lại, cũng không đẩy đi. Vài giây sau, nó sẽ tự trôi ra khỏi khung hình.",
                "Bây giờ hãy để ý tới cảm giác của đôi bàn chân dưới lớp chăn. Cảm nhận độ ấm đang lan nhẹ từ gót chân lên bắp chân, đầu gối rồi tới phần hông. Mỗi điểm chạm giữa cơ thể và chiếc giường đều vững chãi và nâng đỡ bạn trọn vẹn."
            ),
            "Phần 2 · Nhịp thở bốn - sáu" to listOf(
                "Hãy thử một nhịp thở thật nhẹ mà không cần gắng sức. Hít vào qua mũi chậm rãi trong bốn tiếng đếm thầm: một, hai, ba, bốn. Cảm nhận không khí mát đi vào thật êm. Sau đó thả hơi thở ra thật dài trong sáu tiếng đếm: một, hai, ba, bốn, năm, sáu.",
                "Ở cuối mỗi lần thở ra, hãy buông lỏng khoảng giữa hai hàng lông mày. Khuôn mặt dịu lại, đôi môi khép hờ, bàn tay đặt nhẹ cạnh người. Không cần kiểm tra xem mình đã buồn ngủ hay chưa, bởi giấc ngủ luôn giống như chú mèo nhút nhát: càng gọi gắt nó càng trốn, cứ nằm yên thở đều nó sẽ tự lại gần cuộn tròn bên cạnh.",
                "Bầu trời đêm rất rộng, và đêm nay còn rất dịu dàng. Cứ đọc thêm vài dòng nếu thích, hoặc đặt điện thoại xuống bên cạnh bất cứ khi nào bạn thấy đủ bình yên."
            )
        )
    )

    private fun storyLanternGarden() = StoryDraft(
        id = "builtin_lantern_garden",
        title = "Khu Vườn Đèn Lồng Dưới Trăng Mờ",
        author = "Truyện ngắn Dịu",
        subtitle = "Chuyện cổ tích nhẹ nhàng về người gác vườn châm đèn trước giờ ngủ",
        chapters = listOf(
            "Chương 1 · Con đường sỏi trắng" to listOf(
                "Trên sườn đồi thoai thoải phía sau ngôi làng cổ có một khu vườn rộng trồng toàn oải hương, cúc trắng và những khóm trà xanh thấp. Mỗi khi mặt trời lặn hẳn sau rặng núi, người gác vườn tên An lại xách theo chiếc giỏ mây đi dọc con đường sỏi trắng để thắp những chiếc đèn lồng giấy dó.",
                "Đèn trong vườn không sáng rực như đèn lễ hội. Ánh lửa nhỏ bên trong lọc qua lớp giấy mỏng ngả màu hổ phách, chỉ tỏa ra quầng sáng dịu bằng đúng một vòng tay ôm. Dưới thứ ánh sáng ấy, từng giọt sương mới đọng trên lá trà trông như những hạt thủy tinh bé xíu đang ngủ say.",
                "Bước chân An trên sỏi trắng phát ra âm thanh rào rạo thật khẽ. Con gió núi đi ngang qua mang theo hương oải hương thoang thoảng, len qua hàng rào gỗ rồi đổ xuống các mái nhà đang dần tắt đèn trong thung lũng."
            ),
            "Chương 2 · Khi ngọn đèn cuối cùng dịu xuống" to listOf(
                "Mỗi chiếc đèn lồng chỉ chứa vừa đủ lượng dầu cho nửa canh giờ đầu đêm. An bảo rằng khu vườn chỉ cần ánh sáng lúc chạng vạng để tiễn ngày cũ đi cho trọn vẹn; còn khi bóng đêm đã thật sự sâu, hoa cỏ thích bóng tối thuần khiết hơn để uống sương và nghỉ ngơi.",
                "Thắp xong ngọn đèn thứ mười hai gần gốc cây mộc lan già, An ngồi xuống bậc thềm gỗ trước căn chòi nhỏ. Từ đây nhìn xuống, cả ngôi làng đã chìm trong màu xanh thẫm yên bình. Từng ô cửa sổ ấm áp lần lượt khép màn, chỉ còn lại tiếng dế rả rích đều đặn trong bụi cỏ xa.",
                "Ánh đèn giấy dó trước hiên bắt đầu dịu đi từng chút một, chuyển từ vàng mật sang cam ấm, rồi mờ dần thành một đốm sáng bé xíu trước khi tắt hẳn mà không một làn khói. Cả khu vườn, cả ngôi làng và cả người gác vườn cùng nhẹ nhàng bước vào giấc ngủ không mộng mị."
            )
        )
    )
}
