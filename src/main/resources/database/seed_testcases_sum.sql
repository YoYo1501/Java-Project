-- === EXPANDED TESTCASES FOR PROBLEM 1: Sum of Two Numbers ===
-- Để kiểm tra độ mạnh testcase (Stress Testing)

-- Sample Cases (Đã có)
-- Test #1: Normal case đơn giản
-- Input: 5, 3 → Output: 8

-- Test #2: Normal case khác
-- Input: 10, 20 → Output: 30

-- ===== EDGE CASES & CORNER CASES =====

-- Test #3: Cộng số dương lớn
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '1000000000
2000000000', '3000000000', 0);

-- Test #4: Cộng với số 0
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '0
5', '5', 0);

-- Test #5: Cộng 0 với 0
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '0
0', '0', 0);

-- Test #6: Cộng số âm
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '-5
-3', '-8', 0);

-- Test #7: Cộng số âm với dương (âm + dương)
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '-10
20', '10', 0);

-- Test #8: Cộng số dương với âm (dương + âm)
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '15
-5', '10', 0);

-- Test #9: Cộng số âm lớn
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '-1000000000
-2000000000', '-3000000000', 0);

-- Test #10: Hai số bằng nhau
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '7
7', '14', 0);

-- Test #11: Số âm và dương đối xứng (kết quả = 0)
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '100
-100', '0', 0);

-- Test #12: Số 1
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '1
1', '2', 0);

-- Test #13: Số 1 với số lớn
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '1
999999999', '1000000000', 0);

-- Test #14: Cộng từ âm về dương
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '-50
150', '100', 0);

-- Test #15: Cộng từ dương về âm
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '50
-150', '-100', 0);

-- Test #16: Số dương nhỏ + số dương nhỏ
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '1
2', '3', 0);

-- Test #17: Số âm nhỏ + số âm nhỏ
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '-1
-2', '-3', 0);

-- Test #18: Số dương lớn + số dương nhỏ
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '999999999
1', '1000000000', 0);

-- Test #19: Số âm lớn + số dương nhỏ
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '-999999999
1', '-999999998', 0);

-- Test #20: Cộng với INT_MAX giả định (2^31-1 = 2147483647)
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '1000000000
1000000000', '2000000000', 0);

-- Test #21: Cộng với INT_MIN giả định (-(2^31) = -2147483648)
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '-1000000000
-1000000000', '-2000000000', 0);

-- Test #22: Phân tách dấu âm: -5 = âm 5
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '-15
10', '-5', 0);

-- Test #23: Mix: nhiều dấu cộng
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '555
444', '999', 0);

-- Test #24: Mix: đơn giản nhưng kiểm tra format
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '123
456', '579', 0);

-- Test #25: Zero + Zero (again for safety)
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '0
0', '0', 0);

-- Test #26: Negative + same positive = 0
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '-500
500', '0', 0);

-- Test #27: Large positive numbers
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '2000000000
2000000000', '4000000000', 0);

-- Test #28: Large negative numbers
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '-2000000000
-2000000000', '-4000000000', 0);

-- Test #29: Mix with negatives and positives
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '-999
999', '0', 0);

-- Test #30: Random valid case
INSERT INTO testcases (problem_id, input, expected_output, is_sample) 
VALUES (1, '12345
67890', '80235', 0);
