# 📊 Code Analyzer System - Scoring & Evaluation Modules

Tài liệu này định nghĩa các rule nghiệp vụ, công thức toán học và logic đánh giá được đặt tại **Domain Layer** của hệ thống Code Analyzer.

Mục tiêu là chuyển đổi dữ liệu thô (*raw analysis*) từ AI thành các chỉ số năng lực có thể đo lường được.

---

# 1. Module 1: ScoreCalculator (Tính điểm từng bài nộp)

**Nhiệm vụ:**
Tính toán điểm số cuối cùng cho một `Submission` dựa trên kết quả phân tích `AnalysisResult`.

## 📌 Công thức tổng quát

$$
Score_{sub} = (W_{algo} \cdot P_{algo} + W_{opt} \cdot P_{opt}) \cdot C_{ai}
$$

**Trong đó:**

* $Score_{sub}$: Điểm số cuối cùng (thang 100)
* $W_{algo}$: Trọng số thuật toán (mặc định: 0.6)
* $P_{algo}$: Điểm độ khó thuật toán / cấu trúc dữ liệu
* $W_{opt}$: Trọng số tối ưu (mặc định: 0.4)
* $P_{opt}$: Điểm tối ưu (Time + Space)
* $C_{ai}$: Hệ số phạt AI

---

## 1.1. Bảng quy đổi $P_{algo}$ (Điểm Kỹ thuật)

Đánh giá dựa trên `algorithm_tags` và `data_structure_tags`.
Nếu có nhiều tag → lấy **độ khó cao nhất**.

| Mức | Điểm     | Nội dung                                                   |
| --- | -------- | ---------------------------------------------------------- |
| 1   | 10 - 30  | Brute Force, Implementation, Math cơ bản, Array, String    |
| 2   | 40 - 60  | Binary Search, Two Pointers, DFS/BFS, Sorting, Stack/Queue |
| 3   | 70 - 85  | DP cơ bản, Dijkstra, DSU, Trie                             |
| 4   | 90 - 100 | Advanced DP, Segment Tree, Fenwick Tree, HLD               |

---

## 1.2. Bảng quy đổi $P_{opt}$ (Điểm Tối ưu)

| Điểm | Điều kiện                                      |
| ---- | ---------------------------------------------- |
| 100  | Time: $O(1)$ hoặc $O(\log N)$, Space: $O(1)$   |
| 80   | Time: $O(N)$ hoặc $O(N \log N)$, Space: $O(N)$ |
| 50   | Time: $O(N^2)$ hoặc $O(N^3)$                   |
| 20   | Time: $O(2^N)$ hoặc $O(N!)$                    |

---

## 1.3. Bảng quy đổi $C_{ai}$ (AI Penalty)

| Điều kiện                    | Giá trị        |
| ---------------------------- | -------------- |
| $ai_usage_score \le 20$      | $C_{ai} = 1.0$ |
| $20 < ai_usage_score \le 60$ | $C_{ai} = 0.8$ |
| $60 < ai_usage_score \le 85$ | $C_{ai} = 0.4$ |
| $ai_usage_score > 85$        | $C_{ai} = 0.0$ |

---

# 2. Module 2: SkillLevelClassifier (Xếp hạng năng lực)

**Nhiệm vụ:**
Xếp loại user trong một chu kỳ (`period_from → period_to`)

## 📌 Công thức điểm trung bình

$$
S_{avg} = \frac{1}{N} \sum_{i=1}^{N} Score_{sub_i}
$$

* $N$: số bài hợp lệ ($Score_{sub} > 0$)

---

## 📊 Skill Level Map

| Khoảng điểm           | Level        |
| --------------------- | ------------ |
| $S_{avg} < 40$        | Novice       |
| $40 \le S_{avg} < 65$ | Intermediate |
| $65 \le S_{avg} < 85$ | Advanced     |
| $S_{avg} \ge 85$      | Expert       |

---

# 3. Module 3: InsightGenerator (Sinh nhận xét)

**Nhiệm vụ:**
Phân tích lịch sử để sinh:

* Strengths
* Weaknesses
* Recommendations

---

## 3.1. Strengths (Điểm mạnh)

**Điều kiện:**

* Tag xuất hiện $\ge 3$ lần
* Và $P_{opt} \ge 80$

**Ví dụ:**

```json
["Nắm vững Dynamic Programming", "Tối ưu O(N log N) tốt"]
```

---

## 3.2. Weaknesses (Điểm yếu)

### ❌ Trường hợp 1: Lạm dụng AI

* $\ge 3$ bài có $C_{ai} \le 0.4$

👉 Output:

> Lạm dụng AI quá nhiều, thiếu tư duy logic

---

### ❌ Trường hợp 2: Yếu tối ưu

* Tag (ví dụ Graph)
* Có TLE hoặc $P_{opt} \le 50$

👉 Output:

> Yếu trong tối ưu hóa bài toán đồ thị

---

## 3.3. Recommendation (Đề xuất)

Dựa trên Weaknesses:

* Nếu yếu AI:

  > Nên giảm dùng Copilot/ChatGPT để tăng phản xạ code

* Nếu yếu complexity:

  > Ôn lại độ phức tạp, học Binary Search / Hash Map để giảm:

  $$
  O(N^2) \rightarrow O(N)
  $$

---

# ✅ Ghi chú để hiển thị LaTeX trong VS Code

Bạn cần:

* Cài extension: **Markdown Preview Enhanced** hoặc **Markdown+Math**
* Mở preview: `Ctrl + Shift + V`

---

Nếu bạn muốn, tôi có thể:

* convert luôn sang **file SYSTEM_DESIGN.md chuẩn GitHub**
* hoặc tách thành **domain rules JSON / code C++/Java** để bạn implement trực tiếp 🔥
