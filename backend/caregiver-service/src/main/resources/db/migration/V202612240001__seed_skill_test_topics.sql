-- US-03-007: one independently scored test per topic; questions are randomized per session.
-- Safety guidance checked against Red Cross, CDC, NHS and Alzheimer's Association public guidance.
-- https://www.redcross.org/take-a-class/first-aid/performing-first-aid/first-aid-steps
-- https://www.cdc.gov/clean-hands/hcp/clinical-safety/
-- https://www.cdc.gov/falls/prevention/index.html
-- https://www.nhs.uk/conditions/pressure-sores/
-- https://www.alz.org/help-support/caregiving/daily-care/communications
WITH bank(test_code, topic_code, skill_code, question_id, prompt, correct_label, incorrect_label) AS (
    VALUES
    ('TEST_FIRST_AID', 'FIRST_AID', 'TEST_FIRST_AID', 'FIRST_AID-01', 'Người được chăm sóc không đáp ứng và có dấu hiệu nguy hiểm; việc đầu tiên là gì?', 'Gọi cấp cứu và kích hoạt quy trình SOS theo đào tạo', 'Chờ hết ca rồi báo cáo'),
    ('TEST_FIRST_AID', 'FIRST_AID', 'TEST_FIRST_AID', 'FIRST_AID-02', 'Trước khi hỗ trợ một tình huống khẩn cấp, cần kiểm tra điều gì?', 'Mức an toàn của hiện trường và bản thân', 'Chỉ kiểm tra lịch hẹn tiếp theo'),
    ('TEST_FIRST_AID', 'FIRST_AID', 'TEST_FIRST_AID', 'FIRST_AID-03', 'Bạn gặp tình huống vượt quá phạm vi đã được đào tạo; nên làm gì?', 'Gọi người có chuyên môn và làm theo quy trình khẩn cấp', 'Tự thử một thủ thuật chưa được đào tạo'),
    ('TEST_FIRST_AID', 'FIRST_AID', 'TEST_FIRST_AID', 'FIRST_AID-04', 'Người bệnh chảy máu nhiều và tình trạng xấu đi; nên làm gì?', 'Báo cấp cứu ngay và hỗ trợ trong phạm vi được đào tạo', 'Chờ người nhà về mới báo'),
    ('TEST_FIRST_AID', 'FIRST_AID', 'TEST_FIRST_AID', 'FIRST_AID-05', 'Sau khi đã gọi hỗ trợ khẩn cấp, thông tin nào cần truyền đạt?', 'Vị trí, tình trạng quan sát được và thời điểm xảy ra', 'Chỉ nói tên nhân viên'),
    ('TEST_FIRST_AID', 'FIRST_AID', 'TEST_FIRST_AID', 'FIRST_AID-06', 'Khi cấp cứu đã tiếp nhận, nhân viên nên làm gì?', 'Bàn giao diễn biến và ghi nhận sự việc theo quy trình', 'Xóa ghi chép về sự việc'),
    ('TEST_FALL_PREVENTION', 'FALL_PREVENTION', 'TEST_FALL_PREVENTION', 'FALL_PREVENTION-07', 'Lối đi có dây điện và vật cản; cần xử lý thế nào?', 'Dọn lối đi và báo nguy cơ té ngã', 'Để nguyên vì người bệnh đã quen'),
    ('TEST_FALL_PREVENTION', 'FALL_PREVENTION', 'TEST_FALL_PREVENTION', 'FALL_PREVENTION-08', 'Khu vực đi lại thiếu sáng; biện pháp phù hợp là gì?', 'Bổ sung ánh sáng phù hợp và báo gia đình', 'Tắt hẳn đèn để người bệnh ngủ'),
    ('TEST_FALL_PREVENTION', 'FALL_PREVENTION', 'TEST_FALL_PREVENTION', 'FALL_PREVENTION-09', 'Người được chăm sóc vừa ngã và đau nhiều; nên làm gì?', 'Giữ an toàn, gọi hỗ trợ y tế và tránh tự kéo dậy', 'Kéo đứng dậy ngay bằng một tay'),
    ('TEST_FALL_PREVENTION', 'FALL_PREVENTION', 'TEST_FALL_PREVENTION', 'FALL_PREVENTION-10', 'Người được chăm sóc chóng mặt khi đứng lên; nên làm gì?', 'Hỗ trợ ngồi an toàn và báo người phụ trách', 'Yêu cầu đi nhanh để quen'),
    ('TEST_FALL_PREVENTION', 'FALL_PREVENTION', 'TEST_FALL_PREVENTION', 'FALL_PREVENTION-11', 'Dụng cụ trợ đi đã ghi trong kế hoạch chăm sóc; nên làm gì?', 'Chuẩn bị và hỗ trợ dùng đúng kế hoạch', 'Cất đi để tập đi không cần hỗ trợ'),
    ('TEST_FALL_PREVENTION', 'FALL_PREVENTION', 'TEST_FALL_PREVENTION', 'FALL_PREVENTION-12', 'Sàn ướt ở lối đi; cần làm gì?', 'Làm khô hoặc đánh dấu nguy cơ trước khi di chuyển', 'Để người bệnh tự tránh'),
    ('TEST_CHOKING_RESPONSE', 'CHOKING_RESPONSE', 'TEST_CHOKING_RESPONSE', 'CHOKING_RESPONSE-13', 'Người đang ăn không thể nói hoặc thở; cần làm gì?', 'Gọi cấp cứu và hỗ trợ theo kỹ năng sơ cứu đã học', 'Cho uống nước ngay'),
    ('TEST_CHOKING_RESPONSE', 'CHOKING_RESPONSE', 'TEST_CHOKING_RESPONSE', 'CHOKING_RESPONSE-14', 'Người bị sặc vẫn ho mạnh và nói được; nên làm gì?', 'Khuyến khích tiếp tục ho, theo dõi sát và gọi trợ giúp nếu nặng lên', 'Đưa thêm thức ăn để đẩy dị vật'),
    ('TEST_CHOKING_RESPONSE', 'CHOKING_RESPONSE', 'TEST_CHOKING_RESPONSE', 'CHOKING_RESPONSE-15', 'Người bị sặc mất ý thức; nên làm gì?', 'Gọi cấp cứu ngay và làm theo quy trình hồi sức đã được đào tạo', 'Đợi người bệnh tự tỉnh'),
    ('TEST_CHOKING_RESPONSE', 'CHOKING_RESPONSE', 'TEST_CHOKING_RESPONSE', 'CHOKING_RESPONSE-16', 'Trong cơn sặc, không nhìn thấy dị vật trong miệng; nên tránh gì?', 'Không móc mù vào miệng', 'Đưa ngón tay vào quét sâu'),
    ('TEST_CHOKING_RESPONSE', 'CHOKING_RESPONSE', 'TEST_CHOKING_RESPONSE', 'CHOKING_RESPONSE-17', 'Khi hỗ trợ ăn uống cho người có nguy cơ sặc, cần làm gì?', 'Theo tư thế và mức giám sát trong kế hoạch chăm sóc', 'Cho ăn khi đang nằm phẳng'),
    ('TEST_CHOKING_RESPONSE', 'CHOKING_RESPONSE', 'TEST_CHOKING_RESPONSE', 'CHOKING_RESPONSE-18', 'Sau sự cố sặc đã ổn hơn nhưng còn khó thở; nên làm gì?', 'Tiếp tục gọi hỗ trợ y tế và theo dõi', 'Bỏ qua vì đã hết ho'),
    ('TEST_PRESSURE_CARE', 'PRESSURE_CARE', 'TEST_PRESSURE_CARE', 'PRESSURE_CARE-19', 'Người bệnh ít vận động; hành động phòng loét tì đè là gì?', 'Hỗ trợ đổi tư thế theo kế hoạch chăm sóc', 'Để nằm một tư thế cả ngày'),
    ('TEST_PRESSURE_CARE', 'PRESSURE_CARE', 'TEST_PRESSURE_CARE', 'PRESSURE_CARE-20', 'Phát hiện vùng da đổi màu ở điểm tì; nên làm gì?', 'Ghi nhận và báo nhân viên y tế phụ trách', 'Che lại và không báo'),
    ('TEST_PRESSURE_CARE', 'PRESSURE_CARE', 'TEST_PRESSURE_CARE', 'PRESSURE_CARE-21', 'Dùng nệm hỗ trợ giảm áp lực có thay việc đổi tư thế không?', 'Không, vẫn thực hiện kế hoạch đổi tư thế', 'Có, không cần theo dõi nữa'),
    ('TEST_PRESSURE_CARE', 'PRESSURE_CARE', 'TEST_PRESSURE_CARE', 'PRESSURE_CARE-22', 'Khi chăm sóc da, cần chú ý điều gì?', 'Giữ da sạch và xử lý độ ẩm theo kế hoạch', 'Để da ẩm kéo dài'),
    ('TEST_PRESSURE_CARE', 'PRESSURE_CARE', 'TEST_PRESSURE_CARE', 'PRESSURE_CARE-23', 'Người bệnh đau ở vùng tì đè mới xuất hiện; nên làm gì?', 'Báo người phụ trách để đánh giá', 'Chờ đến kỳ báo cáo tuần'),
    ('TEST_PRESSURE_CARE', 'PRESSURE_CARE', 'TEST_PRESSURE_CARE', 'PRESSURE_CARE-24', 'Kế hoạch đổi tư thế chưa rõ; nên làm gì?', 'Hỏi điều dưỡng phụ trách trước khi tự đặt lịch', 'Tự chọn một quy trình bất kỳ'),
    ('TEST_INFECTION_CONTROL', 'INFECTION_CONTROL', 'TEST_INFECTION_CONTROL', 'INFECTION_CONTROL-25', 'Trước và sau khi tiếp xúc người được chăm sóc, cần làm gì?', 'Vệ sinh tay đúng cách', 'Chỉ vệ sinh tay cuối ca'),
    ('TEST_INFECTION_CONTROL', 'INFECTION_CONTROL', 'TEST_INFECTION_CONTROL', 'INFECTION_CONTROL-26', 'Mang găng có thay thế vệ sinh tay không?', 'Không, vẫn vệ sinh tay đúng thời điểm', 'Có, không cần vệ sinh tay'),
    ('TEST_INFECTION_CONTROL', 'INFECTION_CONTROL', 'TEST_INFECTION_CONTROL', 'INFECTION_CONTROL-27', 'Dự kiến tiếp xúc dịch cơ thể; cần làm gì?', 'Dùng phương tiện bảo hộ phù hợp theo quy trình', 'Làm việc tay trần để nhanh hơn'),
    ('TEST_INFECTION_CONTROL', 'INFECTION_CONTROL', 'TEST_INFECTION_CONTROL', 'INFECTION_CONTROL-28', 'Chuyển từ thao tác bẩn sang thao tác sạch trên cùng người bệnh, cần làm gì?', 'Thay găng khi cần và vệ sinh tay theo quy trình', 'Tiếp tục dùng găng bẩn'),
    ('TEST_INFECTION_CONTROL', 'INFECTION_CONTROL', 'TEST_INFECTION_CONTROL', 'INFECTION_CONTROL-29', 'Dụng cụ dùng lại sau chăm sóc; nên làm gì?', 'Làm sạch hoặc xử lý theo quy trình trước khi dùng lại', 'Cất ngay để dùng cho người khác'),
    ('TEST_INFECTION_CONTROL', 'INFECTION_CONTROL', 'TEST_INFECTION_CONTROL', 'INFECTION_CONTROL-30', 'Phát hiện dấu hiệu có thể lây nhiễm; nên làm gì?', 'Báo người phụ trách và áp dụng biện pháp phòng ngừa', 'Giấu thông tin vì sợ hủy ca'),
    ('TEST_DEMENTIA_COMMUNICATION', 'DEMENTIA_COMMUNICATION', 'TEST_DEMENTIA_COMMUNICATION', 'DEMENTIA_COMMUNICATION-31', 'Khi nói chuyện với người sa sút trí tuệ, nên làm gì?', 'Nói bình tĩnh, rõ ràng và hướng vào người đó', 'Nói qua người khác như thể họ không có mặt'),
    ('TEST_DEMENTIA_COMMUNICATION', 'DEMENTIA_COMMUNICATION', 'TEST_DEMENTIA_COMMUNICATION', 'DEMENTIA_COMMUNICATION-32', 'Người được chăm sóc cần lâu để trả lời; nên làm gì?', 'Cho thêm thời gian và kiên nhẫn', 'Ngắt lời liên tục'),
    ('TEST_DEMENTIA_COMMUNICATION', 'DEMENTIA_COMMUNICATION', 'TEST_DEMENTIA_COMMUNICATION', 'DEMENTIA_COMMUNICATION-33', 'Khi hướng dẫn hoạt động, cách nói phù hợp là gì?', 'Dùng câu ngắn và từng bước đơn giản', 'Đưa nhiều chỉ dẫn cùng lúc'),
    ('TEST_DEMENTIA_COMMUNICATION', 'DEMENTIA_COMMUNICATION', 'TEST_DEMENTIA_COMMUNICATION', 'DEMENTIA_COMMUNICATION-34', 'Người bệnh tỏ ra lo lắng; nên làm gì?', 'Trấn an và lắng nghe cảm xúc', 'Tranh cãi để chứng minh họ sai'),
    ('TEST_DEMENTIA_COMMUNICATION', 'DEMENTIA_COMMUNICATION', 'TEST_DEMENTIA_COMMUNICATION', 'DEMENTIA_COMMUNICATION-35', 'Người bệnh có sở thích riêng; nên làm gì?', 'Tôn trọng và hỏi cách họ muốn được hỗ trợ', 'Bỏ qua mọi lựa chọn của họ'),
    ('TEST_DEMENTIA_COMMUNICATION', 'DEMENTIA_COMMUNICATION', 'TEST_DEMENTIA_COMMUNICATION', 'DEMENTIA_COMMUNICATION-36', 'Khi giao tiếp khó khăn, cần kiểm tra gì?', 'Môi trường, ánh sáng và phương tiện hỗ trợ nghe nhìn', 'Mặc định họ không thể hiểu gì'),
    ('TEST_SOS_PROTOCOL', 'SOS_PROTOCOL', 'TEST_SOS_PROTOCOL', 'SOS_PROTOCOL-37', 'Có nguy cơ đe dọa tính mạng trong ca; hành động phù hợp là gì?', 'Gọi cấp cứu và kích hoạt SOS theo quy trình', 'Chỉ nhắn tin sau khi hết ca'),
    ('TEST_SOS_PROTOCOL', 'SOS_PROTOCOL', 'TEST_SOS_PROTOCOL', 'SOS_PROTOCOL-38', 'Khi kích hoạt SOS, thông tin nào giúp đội hỗ trợ tới nơi?', 'Vị trí hiện tại và mô tả ngắn tình huống', 'Chỉ gửi đánh giá dịch vụ'),
    ('TEST_SOS_PROTOCOL', 'SOS_PROTOCOL', 'TEST_SOS_PROTOCOL', 'SOS_PROTOCOL-39', 'Trong lúc chờ hỗ trợ, nhân viên nên làm gì?', 'Giữ an toàn và làm theo hướng dẫn của điều phối/cấp cứu', 'Rời đi mà không bàn giao'),
    ('TEST_SOS_PROTOCOL', 'SOS_PROTOCOL', 'TEST_SOS_PROTOCOL', 'SOS_PROTOCOL-40', 'Có dữ liệu sức khỏe nhạy cảm trong sự cố; nên chia sẻ ở đâu?', 'Qua kênh được phép và chỉ cho người cần xử lý', 'Đăng công khai lên mạng xã hội'),
    ('TEST_SOS_PROTOCOL', 'SOS_PROTOCOL', 'TEST_SOS_PROTOCOL', 'SOS_PROTOCOL-41', 'Sau sự cố, cần ghi nhận gì?', 'Diễn biến thực tế và thời điểm theo quy trình báo cáo', 'Tự sửa thông tin để tránh trách nhiệm'),
    ('TEST_SOS_PROTOCOL', 'SOS_PROTOCOL', 'TEST_SOS_PROTOCOL', 'SOS_PROTOCOL-42', 'Nếu không thể thao tác SOS trên ứng dụng, nên làm gì?', 'Dùng kênh liên lạc khẩn cấp dự phòng và gọi cấp cứu khi cần', 'Không báo cho ai')
), grouped AS (
    SELECT test_code,
           jsonb_agg(jsonb_build_object(
               'id', question_id,
               'topicCode', topic_code,
               'prompt', prompt,
               'options', jsonb_build_array(
                   jsonb_build_object('id', 'a', 'label',
                       CASE WHEN right(question_id, 2)::integer % 2 = 0 THEN incorrect_label ELSE correct_label END),
                   jsonb_build_object('id', 'b', 'label',
                       CASE WHEN right(question_id, 2)::integer % 2 = 0 THEN correct_label ELSE incorrect_label END)
               ),
               'correctOptionId', CASE WHEN right(question_id, 2)::integer % 2 = 0 THEN 'b' ELSE 'a' END,
               'skillCode', skill_code
           ) ORDER BY question_id) AS questions
    FROM bank
    GROUP BY test_code
)
INSERT INTO caregiver_tests
    (id, test_code, test_version, questions, passing_score, time_limit_minutes, active,
     created_at, updated_at, version)
SELECT gen_random_uuid(), test_code, 1, questions, 80, 20, true, now(), now(), 0
FROM grouped
ON CONFLICT (test_code, test_version) DO NOTHING;
