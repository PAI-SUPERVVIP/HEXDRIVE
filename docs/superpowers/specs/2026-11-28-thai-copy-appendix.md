# Copy appendix — Thai labels for phase 2

Companion to `2026-11-28-thai-labels-everywhere-design.md`. Every string here
is **copy**: transcribe exactly into the code, no paraphrasing on the way.
(English column = the source string each Thai label replaces on screen.)

Counts: A = 15 already approved (record only), B = 86 new PID labels,
C = 16 monitor labels, D = 208 DTC descriptions + 3 generated sentences,
E = 6 kind strings, F = 14 area phrases.

Machine-verified against the source: B covers exactly the 86 defined PIDs
that lack a label, D matches `DTC_TEXT` 1:1 (208 codes, none missing/extra),
A matches `TH_NAMES` exactly.

## A. Existing 15 (phase 1, unchanged — do not touch)

| PID | Thai label |
|---|---|
| 0x0C | รอบเครื่องยนต์ |
| 0x05 | อุณหภูมิน้ำหล่อเย็น |
| 0x46 | อุณหภูมิอากาศภายนอก |
| 0x10 | ปริมาณอากาศไอดีรอบเดินเบา |
| 0x0B | แรงดันภายในท่อร่วมไอดี |
| 0x11 | ตำแหน่งลิ้นเร่ง |
| 0x0E | องศาจุดระเบิด |
| 0x42 | แรงดันแบตเตอร์รี่ |
| 0x44 | ส่วนผสมระหว่างอากาศต่อน้ำมันเชื้อเพลิง |
| 0x06 | การปรับชดเชยการฉีดน้ำมันระยะสั้น (STFT) |
| 0x07 | การปรับชดเชยการฉีดน้ำมันระยะยาว (LTF) |
| 0x0D | ความเร็วรถ |
| 0xA4 | สถานะของเกียร์ |
| 0x2C | วาล์วควบคุมบำบัดไอเสีย |
| 0x2E | วาล์วควบคุมไอระเหย |

## B. New PID labels (86)

| PID | English `name` | Thai label |
|---|---|---|
| 0x03 | Fuel system status | สถานะระบบเชื้อเพลิง |
| 0x04 | Engine load | ภาระเครื่องยนต์ |
| 0x08 | Short-term fuel trim B2 | การปรับชดเชยการฉีดน้ำมันระยะสั้น B2 (STFT) |
| 0x09 | Long-term fuel trim B2 | การปรับชดเชยการฉีดน้ำมันระยะยาว B2 (LTF) |
| 0x0A | Fuel pressure | แรงดันเชื้อเพลิง |
| 0x0F | Intake air temperature | อุณหภูมิอากาศเข้า |
| 0x12 | Secondary air status | สถานะอากาศเสริม |
| 0x13 | O₂ sensors present | เซนเซอร์ออกซิเจนที่ตรวจพบ |
| 0x14 | O₂ sensor 1 voltage | แรงดันเซนเซอร์ออกซิเจน 1 |
| 0x15 | O₂ sensor 2 voltage | แรงดันเซนเซอร์ออกซิเจน 2 |
| 0x16 | O₂ sensor 3 voltage | แรงดันเซนเซอร์ออกซิเจน 3 |
| 0x17 | O₂ sensor 4 voltage | แรงดันเซนเซอร์ออกซิเจน 4 |
| 0x18 | O₂ sensor 5 voltage | แรงดันเซนเซอร์ออกซิเจน 5 |
| 0x19 | O₂ sensor 6 voltage | แรงดันเซนเซอร์ออกซิเจน 6 |
| 0x1A | O₂ sensor 7 voltage | แรงดันเซนเซอร์ออกซิเจน 7 |
| 0x1B | O₂ sensor 8 voltage | แรงดันเซนเซอร์ออกซิเจน 8 |
| 0x1C | OBD standard | มาตรฐาน OBD |
| 0x1D | O₂ sensors present (4 banks) | เซนเซอร์ออกซิเจนที่ตรวจพบ (4 ธนาคาร) |
| 0x1E | Power take-off | สถานะเพลารับกำลัง (PTO) |
| 0x1F | Run time since start | เวลาทำงานตั้งแต่สตาร์ท |
| 0x21 | Distance with MIL on | ระยะทางที่ไฟ MIL ติด |
| 0x22 | Fuel rail pressure (rel.) | แรงดันรางเชื้อเพลิง (สัมพัทธ์) |
| 0x23 | Fuel rail gauge pressure | แรงดันรางเชื้อเพลิง (มาตรวัด) |
| 0x24 | O₂ sensor 1 λ (voltage) | ค่า λ เซนเซอร์ออกซิเจน 1 (แรงดัน) |
| 0x25 | O₂ sensor 2 λ (voltage) | ค่า λ เซนเซอร์ออกซิเจน 2 (แรงดัน) |
| 0x26 | O₂ sensor 3 λ (voltage) | ค่า λ เซนเซอร์ออกซิเจน 3 (แรงดัน) |
| 0x27 | O₂ sensor 4 λ (voltage) | ค่า λ เซนเซอร์ออกซิเจน 4 (แรงดัน) |
| 0x28 | O₂ sensor 5 λ (voltage) | ค่า λ เซนเซอร์ออกซิเจน 5 (แรงดัน) |
| 0x29 | O₂ sensor 6 λ (voltage) | ค่า λ เซนเซอร์ออกซิเจน 6 (แรงดัน) |
| 0x2A | O₂ sensor 7 λ (voltage) | ค่า λ เซนเซอร์ออกซิเจน 7 (แรงดัน) |
| 0x2B | O₂ sensor 8 λ (voltage) | ค่า λ เซนเซอร์ออกซิเจน 8 (แรงดัน) |
| 0x2D | EGR error | ความคลาดเคลื่อน EGR |
| 0x2F | Fuel tank level | ระดับเชื้อเพลิงในถัง |
| 0x30 | Warm-ups since codes cleared | จำนวนครั้งวอร์มเครื่องหลังล้างรหัส |
| 0x31 | Distance since codes cleared | ระยะทางหลังล้างรหัส |
| 0x32 | Evap vapour pressure | แรงดันไอระเหย (Evap) |
| 0x33 | Barometric pressure | แรงดันบรรยากาศ |
| 0x34 | O₂ sensor 1 λ (current) | ค่า λ เซนเซอร์ออกซิเจน 1 (กระแส) |
| 0x35 | O₂ sensor 2 λ (current) | ค่า λ เซนเซอร์ออกซิเจน 2 (กระแส) |
| 0x36 | O₂ sensor 3 λ (current) | ค่า λ เซนเซอร์ออกซิเจน 3 (กระแส) |
| 0x37 | O₂ sensor 4 λ (current) | ค่า λ เซนเซอร์ออกซิเจน 4 (กระแส) |
| 0x38 | O₂ sensor 5 λ (current) | ค่า λ เซนเซอร์ออกซิเจน 5 (กระแส) |
| 0x39 | O₂ sensor 6 λ (current) | ค่า λ เซนเซอร์ออกซิเจน 6 (กระแส) |
| 0x3A | O₂ sensor 7 λ (current) | ค่า λ เซนเซอร์ออกซิเจน 7 (กระแส) |
| 0x3B | O₂ sensor 8 λ (current) | ค่า λ เซนเซอร์ออกซิเจน 8 (กระแส) |
| 0x3C | Catalyst temp B1S1 | อุณหภูมิตัวแปลงไอเสีย B1S1 |
| 0x3D | Catalyst temp B2S1 | อุณหภูมิตัวแปลงไอเสีย B2S1 |
| 0x3E | Catalyst temp B1S2 | อุณหภูมิตัวแปลงไอเสีย B1S2 |
| 0x3F | Catalyst temp B2S2 | อุณหภูมิตัวแปลงไอเสีย B2S2 |
| 0x43 | Absolute load | ภาระสัมบูรณ์ |
| 0x45 | Relative throttle position | ตำแหน่งลิ้นเร่งสัมพัทธ์ |
| 0x47 | Throttle position B | ตำแหน่งลิ้นเร่ง B |
| 0x48 | Throttle position C | ตำแหน่งลิ้นเร่ง C |
| 0x49 | Accelerator pedal D | แป้นเร่ง D |
| 0x4A | Accelerator pedal E | แป้นเร่ง E |
| 0x4B | Accelerator pedal F | แป้นเร่ง F |
| 0x4C | Commanded throttle actuator | คำสั่งตัวขับลิ้นเร่ง |
| 0x4D | Time run with MIL on | เวลาทำงานขณะไฟ MIL ติด |
| 0x4E | Time since codes cleared | เวลาหลังล้างรหัส |
| 0x4F | Maximum ratings | ค่าสูงสุดจากระบบ |
| 0x50 | Maximum air flow | อัตราอากาศไอดีสูงสุด |
| 0x51 | Fuel type | ชนิดเชื้อเพลิง |
| 0x52 | Ethanol fuel | ส่วนผสมเอทานอล |
| 0x53 | Evap vapour pressure (abs.) | แรงดันไอระเหย (สัมบูรณ์) |
| 0x54 | Evap vapour pressure (wide) | แรงดันไอระเหย (ช่วงกว้าง) |
| 0x55 | Short-term O₂ trim B1/B3 | การปรับชดเชย O₂ ระยะสั้น B1/B3 |
| 0x56 | Long-term O₂ trim B1/B3 | การปรับชดเชย O₂ ระยะยาว B1/B3 |
| 0x57 | Short-term O₂ trim B2/B4 | การปรับชดเชย O₂ ระยะสั้น B2/B4 |
| 0x58 | Long-term O₂ trim B2/B4 | การปรับชดเชย O₂ ระยะยาว B2/B4 |
| 0x59 | Fuel rail absolute pressure | แรงดันรางเชื้อเพลิงสัมบูรณ์ |
| 0x5A | Relative pedal position | ตำแหน่งแป้นเร่งสัมพัทธ์ |
| 0x5B | Hybrid battery remaining | แบตเตอรี่ไฮบริดคงเหลือ |
| 0x5C | Engine oil temperature | อุณหภูมิน้ำมันเครื่อง |
| 0x5D | Fuel injection timing | องศาจุดฉีดน้ำมัน |
| 0x5E | Engine fuel rate | อัตราสิ้นเปลืองเชื้อเพลิง |
| 0x5F | Emission requirements | ข้อกำหนดการปล่อยมลพิษ |
| 0x61 | Driver demand torque | แรงบิดที่คนขับเรียกใช้ |
| 0x62 | Actual engine torque | แรงบิดจริงของเครื่องยนต์ |
| 0x63 | Engine reference torque | แรงบิดอ้างอิงของเครื่องยนต์ |
| 0x64 | Engine torque points | จุดแรงบิดของเครื่องยนต์ |
| 0x66 | Mass air flow sensor | เซนเซอร์วัดอากาศไอดี |
| 0x67 | Coolant temperature sensors | เซนเซอร์อุณหภูมิน้ำหล่อเย็น |
| 0x68 | Intake air temperature sensors | เซนเซอร์อุณหภูมิอากาศเข้า |
| 0x8E | Engine friction torque | แรงบิดเสียดสีของเครื่องยนต์ |
| 0xA2 | Cylinder fuel rate | อัตราเชื้อเพลิงต่อกระบอกสูบ |
| 0xA6 | Odometer | ระยะไมล์สะสม |

## C. Monitor labels (16)

| English `Monitor.name` | Thai label |
|---|---|
| Misfire | การติดเครื่องยนต์สะดุด |
| Fuel system | ระบบเชื้อเพลิง |
| Components | อุปกรณ์ควบคุมมลพิษ |
| Catalyst | ตัวแปลงไอเสีย |
| Heated catalyst | ตัวแปลงไอเสียแบบให้ความร้อน |
| Evaporative system | ระบบระเหยน้ำมัน |
| Secondary air system | ระบบอากาศเสริม |
| A/C refrigerant | สารทำความเย็นเครื่องปรับอากาศ |
| Oxygen sensor | เซนเซอร์ออกซิเจน |
| Oxygen sensor heater | ฮีตเตอร์เซนเซอร์ออกซิเจน |
| EGR / VVT system | ระบบ EGR / VVT |
| NMHC catalyst | ตัวแปลงไอเสีย NMHC |
| NOx / SCR aftertreatment | ระบบบำบัด NOx / SCR |
| Boost pressure | แรงดันอัดเทอร์โบ |
| Exhaust gas sensor | เซนเซอร์ก๊าซไอเสีย |
| Particulate filter | ตัวกรองอนุภาค |

## D. DTC descriptions (208 + 3 generated)

| Code | English | Thai |
|---|---|---|
| P0010 | Camshaft position actuator circuit (bank 1) | วงจรตัวขับตำแหน่งเพลาตีน (ธนาคาร 1) |
| P0011 | Camshaft timing over-advanced or system performance (bank 1) | จังหวะเพลาตีนเร็วเกินไปหรือประสิทธิภาพระบบผิดปกติ (ธนาคาร 1) |
| P0012 | Camshaft timing over-retarded (bank 1) | จังหวะเพลาตีนช้าเกินไป (ธนาคาร 1) |
| P0013 | Exhaust camshaft position actuator circuit (bank 1) | วงจรตัวขับตำแหน่งเพลาตีนไอเสีย (ธนาคาร 1) |
| P0014 | Exhaust camshaft timing over-advanced (bank 1) | จังหวะเพลาตีนไอเสียเร็วเกินไป (ธนาคาร 1) |
| P0016 | Crankshaft/camshaft position correlation (bank 1 sensor A) | ความสัมพันธ์ตำแหน่งเพลาข้อเหวี่ยง/เพลาตีน (ธนาคาร 1 เซนเซอร์ A) |
| P0017 | Crankshaft/camshaft position correlation (bank 1 sensor B) | ความสัมพันธ์ตำแหน่งเพลาข้อเหวี่ยง/เพลาตีน (ธนาคาร 1 เซนเซอร์ B) |
| P0018 | Crankshaft/camshaft position correlation (bank 2 sensor A) | ความสัมพันธ์ตำแหน่งเพลาข้อเหวี่ยง/เพลาตีน (ธนาคาร 2 เซนเซอร์ A) |
| P0020 | Camshaft position actuator circuit (bank 2) | วงจรตัวขับตำแหน่งเพลาตีน (ธนาคาร 2) |
| P0021 | Camshaft timing over-advanced or system performance (bank 2) | จังหวะเพลาตีนเร็วเกินไปหรือประสิทธิภาพระบบผิดปกติ (ธนาคาร 2) |
| P0030 | O₂ sensor heater control circuit (bank 1 sensor 1) | วงจรควบคุมฮีตเตอร์เซนเซอร์ออกซิเจน (ธนาคาร 1 เซนเซอร์ 1) |
| P0036 | O₂ sensor heater control circuit (bank 1 sensor 2) | วงจรควบคุมฮีตเตอร์เซนเซอร์ออกซิเจน (ธนาคาร 1 เซนเซอร์ 2) |
| P0068 | MAP/MAF – throttle position correlation | ความสัมพันธ์ MAP/MAF กับตำแหน่งลิ้นเร่ง |
| P0087 | Fuel rail/system pressure too low | แรงดันราง/ระบบเชื้อเพลิงต่ำเกินไป |
| P0088 | Fuel rail/system pressure too high | แรงดันราง/ระบบเชื้อเพลิงสูงเกินไป |
| P0100 | Mass air flow circuit malfunction | วงจรวัดอากาศไอดีทำงานผิดพลาด |
| P0101 | Mass air flow circuit range/performance | ช่วง/ประสิทธิภาพวัดอากาศไอดีผิดปกติ |
| P0102 | Mass air flow circuit low input | สัญญาณเข้าวัดอากาศไอดีต่ำ |
| P0103 | Mass air flow circuit high input | สัญญาณเข้าวัดอากาศไอดีสูง |
| P0105 | Manifold absolute pressure circuit malfunction | วงจรมาตรวัดความดันท่อร่วมไอดีทำงานผิดพลาด |
| P0106 | Manifold absolute pressure circuit range/performance | ช่วง/ประสิทธิภาพมาตรวัดความดันท่อร่วมไอดีผิดปกติ |
| P0107 | Manifold absolute pressure circuit low input | สัญญาณเข้ามาตรวัดความดันท่อร่วมไอดีต่ำ |
| P0108 | Manifold absolute pressure circuit high input | สัญญาณเข้ามาตรวัดความดันท่อร่วมไอดีสูง |
| P0110 | Intake air temperature circuit malfunction | วงจรเซนเซอร์อุณหภูมิอากาศเข้าทำงานผิดพลาด |
| P0112 | Intake air temperature circuit low input | สัญญาณเข้าเซนเซอร์อุณหภูมิอากาศเข้าต่ำ |
| P0113 | Intake air temperature circuit high input | สัญญาณเข้าเซนเซอร์อุณหภูมิอากาศเข้าสูง |
| P0115 | Engine coolant temperature circuit malfunction | วงจรเซนเซอร์อุณหภูมิน้ำหล่อเย็นทำงานผิดพลาด |
| P0116 | Engine coolant temperature circuit range/performance | ช่วง/ประสิทธิภาพเซนเซอร์อุณหภูมิน้ำหล่อเย็นผิดปกติ |
| P0117 | Engine coolant temperature circuit low input | สัญญาณเข้าเซนเซอร์อุณหภูมิน้ำหล่อเย็นต่ำ |
| P0118 | Engine coolant temperature circuit high input | สัญญาณเข้าเซนเซอร์อุณหภูมิน้ำหล่อเย็นสูง |
| P0120 | Throttle/pedal position sensor A circuit malfunction | วงจรเซนเซอร์ตำแหน่งลิ้นเร่ง/แป้นเร่ง A ทำงานผิดพลาด |
| P0121 | Throttle/pedal position sensor A range/performance | ช่วง/ประสิทธิภาพเซนเซอร์ตำแหน่งลิ้นเร่ง/แป้นเร่ง A ผิดปกติ |
| P0122 | Throttle/pedal position sensor A low input | สัญญาณเข้าเซนเซอร์ตำแหน่งลิ้นเร่ง/แป้นเร่ง A ต่ำ |
| P0123 | Throttle/pedal position sensor A high input | สัญญาณเข้าเซนเซอร์ตำแหน่งลิ้นเร่ง/แป้นเร่ง A สูง |
| P0125 | Insufficient coolant temperature for closed-loop fuel control | อุณหภูมิน้ำหล่อเย็นไม่พอสำหรับควบคุมเชื้อเพลิงแบบวงปิด |
| P0128 | Coolant thermostat (coolant temperature below regulating temperature) | วาล์วน้ำหล่อเย็นทำงานผิดปกติ (อุณหภูมิต่ำกว่าอุณหภูมิควบคุม) |
| P0130 | O₂ sensor circuit malfunction (bank 1 sensor 1) | วงจรเซนเซอร์ออกซิเจนทำงานผิดพลาด (ธนาคาร 1 เซนเซอร์ 1) |
| P0131 | O₂ sensor circuit low voltage (bank 1 sensor 1) | แรงดันเซนเซอร์ออกซิเจนต่ำ (ธนาคาร 1 เซนเซอร์ 1) |
| P0132 | O₂ sensor circuit high voltage (bank 1 sensor 1) | แรงดันเซนเซอร์ออกซิเจนสูง (ธนาคาร 1 เซนเซอร์ 1) |
| P0133 | O₂ sensor circuit slow response (bank 1 sensor 1) | เซนเซอร์ออกซิเจนตอบสนองช้า (ธนาคาร 1 เซนเซอร์ 1) |
| P0134 | O₂ sensor circuit no activity detected (bank 1 sensor 1) | ไม่พบสัญญาณเซนเซอร์ออกซิเจน (ธนาคาร 1 เซนเซอร์ 1) |
| P0135 | O₂ sensor heater circuit malfunction (bank 1 sensor 1) | วงจรฮีตเตอร์เซนเซอร์ออกซิเจนทำงานผิดพลาด (ธนาคาร 1 เซนเซอร์ 1) |
| P0136 | O₂ sensor circuit malfunction (bank 1 sensor 2) | วงจรเซนเซอร์ออกซิเจนทำงานผิดพลาด (ธนาคาร 1 เซนเซอร์ 2) |
| P0137 | O₂ sensor circuit low voltage (bank 1 sensor 2) | แรงดันเซนเซอร์ออกซิเจนต่ำ (ธนาคาร 1 เซนเซอร์ 2) |
| P0138 | O₂ sensor circuit high voltage (bank 1 sensor 2) | แรงดันเซนเซอร์ออกซิเจนสูง (ธนาคาร 1 เซนเซอร์ 2) |
| P0139 | O₂ sensor circuit slow response (bank 1 sensor 2) | เซนเซอร์ออกซิเจนตอบสนองช้า (ธนาคาร 1 เซนเซอร์ 2) |
| P0140 | O₂ sensor circuit no activity detected (bank 1 sensor 2) | ไม่พบสัญญาณเซนเซอร์ออกซิเจน (ธนาคาร 1 เซนเซอร์ 2) |
| P0141 | O₂ sensor heater circuit malfunction (bank 1 sensor 2) | วงจรฮีตเตอร์เซนเซอร์ออกซิเจนทำงานผิดพลาด (ธนาคาร 1 เซนเซอร์ 2) |
| P0150 | O₂ sensor circuit malfunction (bank 2 sensor 1) | วงจรเซนเซอร์ออกซิเจนทำงานผิดพลาด (ธนาคาร 2 เซนเซอร์ 1) |
| P0151 | O₂ sensor circuit low voltage (bank 2 sensor 1) | แรงดันเซนเซอร์ออกซิเจนต่ำ (ธนาคาร 2 เซนเซอร์ 1) |
| P0152 | O₂ sensor circuit high voltage (bank 2 sensor 1) | แรงดันเซนเซอร์ออกซิเจนสูง (ธนาคาร 2 เซนเซอร์ 1) |
| P0153 | O₂ sensor circuit slow response (bank 2 sensor 1) | เซนเซอร์ออกซิเจนตอบสนองช้า (ธนาคาร 2 เซนเซอร์ 1) |
| P0154 | O₂ sensor circuit no activity detected (bank 2 sensor 1) | ไม่พบสัญญาณเซนเซอร์ออกซิเจน (ธนาคาร 2 เซนเซอร์ 1) |
| P0155 | O₂ sensor heater circuit malfunction (bank 2 sensor 1) | วงจรฮีตเตอร์เซนเซอร์ออกซิเจนทำงานผิดพลาด (ธนาคาร 2 เซนเซอร์ 1) |
| P0156 | O₂ sensor circuit malfunction (bank 2 sensor 2) | วงจรเซนเซอร์ออกซิเจนทำงานผิดพลาด (ธนาคาร 2 เซนเซอร์ 2) |
| P0157 | O₂ sensor circuit low voltage (bank 2 sensor 2) | แรงดันเซนเซอร์ออกซิเจนต่ำ (ธนาคาร 2 เซนเซอร์ 2) |
| P0158 | O₂ sensor circuit high voltage (bank 2 sensor 2) | แรงดันเซนเซอร์ออกซิเจนสูง (ธนาคาร 2 เซนเซอร์ 2) |
| P0161 | O₂ sensor heater circuit malfunction (bank 2 sensor 2) | วงจรฮีตเตอร์เซนเซอร์ออกซิเจนทำงานผิดพลาด (ธนาคาร 2 เซนเซอร์ 2) |
| P0170 | Fuel trim malfunction (bank 1) | การปรับเชื้อเพลิงทำงานผิดพลาด (ธนาคาร 1) |
| P0171 | System too lean (bank 1) | ส่วนผสมบางเกินไป (ธนาคาร 1) |
| P0172 | System too rich (bank 1) | ส่วนผสมข้นเกินไป (ธนาคาร 1) |
| P0173 | Fuel trim malfunction (bank 2) | การปรับเชื้อเพลิงทำงานผิดพลาด (ธนาคาร 2) |
| P0174 | System too lean (bank 2) | ส่วนผสมบางเกินไป (ธนาคาร 2) |
| P0175 | System too rich (bank 2) | ส่วนผสมข้นเกินไป (ธนาคาร 2) |
| P0190 | Fuel rail pressure sensor circuit malfunction | วงจรสัญญาณเซนเซอร์แรงดันรางเชื้อเพลิงทำงานผิดพลาด |
| P0191 | Fuel rail pressure sensor range/performance | ช่วง/ประสิทธิภาพเซนเซอร์แรงดันรางเชื้อเพลิงผิดปกติ |
| P0192 | Fuel rail pressure sensor low input | สัญญาณเข้าเซนเซอร์แรงดันรางเชื้อเพลิงต่ำ |
| P0193 | Fuel rail pressure sensor high input | สัญญาณเข้าเซนเซอร์แรงดันรางเชื้อเพลิงสูง |
| P0200 | Injector circuit malfunction | วงจรหัวฉีดทำงานผิดพลาด |
| P0217 | Engine overheat condition | เครื่องยนต์ร้อนจัด |
| P0219 | Engine overspeed condition | เครื่องยนต์รอบเกินกำหนด |
| P0220 | Throttle/pedal position sensor B circuit malfunction | วงจรเซนเซอร์ตำแหน่งลิ้นเร่ง/แป้นเร่ง B ทำงานผิดพลาด |
| P0221 | Throttle/pedal position sensor B range/performance | ช่วง/ประสิทธิภาพเซนเซอร์ตำแหน่งลิ้นเร่ง/แป้นเร่ง B ผิดปกติ |
| P0222 | Throttle/pedal position sensor B low input | สัญญาณเข้าเซนเซอร์ตำแหน่งลิ้นเร่ง/แป้นเร่ง B ต่ำ |
| P0223 | Throttle/pedal position sensor B high input | สัญญาณเข้าเซนเซอร์ตำแหน่งลิ้นเร่ง/แป้นเร่ง B สูง |
| P0230 | Fuel pump primary circuit malfunction | วงจรปั๊มน้ำมันเชื้อเพลิงขั้นแรกทำงานผิดพลาด |
| P0234 | Turbo/supercharger overboost condition | เทอร์โบ/ซูเปอร์ชาร์จ์อัดเกินกำหนด |
| P0235 | Turbo/supercharger boost sensor A circuit | วงจรเซนเซอร์แรงดันอัดเทอร์โบ A |
| P0236 | Turbo/supercharger boost sensor A range/performance | ช่วง/ประสิทธิภาพเซนเซอร์แรงดันอัดเทอร์โบ A ผิดปกติ |
| P0237 | Turbo/supercharger boost sensor A low input | สัญญาณเข้าเซนเซอร์แรงดันอัดเทอร์โบ A ต่ำ |
| P0238 | Turbo/supercharger boost sensor A high input | สัญญาณเข้าเซนเซอร์แรงดันอัดเทอร์โบ A สูง |
| P0261 | Cylinder 1 injector circuit low | วงจรหัวฉีดกระบอกสูบ 1 ต่ำ |
| P0262 | Cylinder 1 injector circuit high | วงจรหัวฉีดกระบอกสูบ 1 สูง |
| P0263 | Cylinder 1 contribution/balance | กระบอกสูบ 1 ทำงานไม่สมดุล |
| P0299 | Turbo/supercharger underboost condition | เทอร์โบ/ซูเปอร์ชาร์จ์อัดไม่ถึงกำหนด |
| P0300 | Random/multiple cylinder misfire detected | ตรวจพบการติดสะดุดแบบสุ่ม/หลายกระบอกสูบ |
| P0313 | Misfire detected with low fuel | ตรวจพบการติดสะดุดขณะน้ำมันใกล้หมด |
| P0315 | Crankshaft position system variation not learned | ยังไม่เรียนรู้ค่าแปรผันของเพลาข้อเหวี่ยง |
| P0325 | Knock sensor 1 circuit malfunction (bank 1) | วงจรสัญญาณเซนเซอร์น็อค 1 ทำงานผิดพลาด (ธนาคาร 1) |
| P0326 | Knock sensor 1 circuit range/performance (bank 1) | ช่วง/ประสิทธิภาพเซนเซอร์น็อค 1 ผิดปกติ (ธนาคาร 1) |
| P0327 | Knock sensor 1 circuit low input (bank 1) | สัญญาณเข้าเซนเซอร์น็อค 1 ต่ำ (ธนาคาร 1) |
| P0328 | Knock sensor 1 circuit high input (bank 1) | สัญญาณเข้าเซนเซอร์น็อค 1 สูง (ธนาคาร 1) |
| P0330 | Knock sensor 2 circuit malfunction (bank 2) | วงจรสัญญาณเซนเซอร์น็อค 2 ทำงานผิดพลาด (ธนาคาร 2) |
| P0335 | Crankshaft position sensor A circuit malfunction | วงจรเซนเซอร์ตำแหน่งเพลาข้อเหวี่ยง A ทำงานผิดพลาด |
| P0336 | Crankshaft position sensor A range/performance | ช่วง/ประสิทธิภาพเซนเซอร์ตำแหน่งเพลาข้อเหวี่ยง A ผิดปกติ |
| P0337 | Crankshaft position sensor A low input | สัญญาณเข้าเซนเซอร์ตำแหน่งเพลาข้อเหวี่ยง A ต่ำ |
| P0338 | Crankshaft position sensor A high input | สัญญาณเข้าเซนเซอร์ตำแหน่งเพลาข้อเหวี่ยง A สูง |
| P0339 | Crankshaft position sensor A circuit intermittent | วงจรเซนเซอร์ตำแหน่งเพลาข้อเหวี่ยง A ต่อขัดเป็นระยะ |
| P0340 | Camshaft position sensor A circuit malfunction (bank 1) | วงจรเซนเซอร์ตำแหน่งเพลาตีน A ทำงานผิดพลาด (ธนาคาร 1) |
| P0341 | Camshaft position sensor A range/performance (bank 1) | ช่วง/ประสิทธิภาพเซนเซอร์ตำแหน่งเพลาตีน A ผิดปกติ (ธนาคาร 1) |
| P0342 | Camshaft position sensor A low input (bank 1) | สัญญาณเข้าเซนเซอร์ตำแหน่งเพลาตีน A ต่ำ (ธนาคาร 1) |
| P0343 | Camshaft position sensor A high input (bank 1) | สัญญาณเข้าเซนเซอร์ตำแหน่งเพลาตีน A สูง (ธนาคาร 1) |
| P0345 | Camshaft position sensor A circuit malfunction (bank 2) | วงจรเซนเซอร์ตำแหน่งเพลาตีน A ทำงานผิดพลาด (ธนาคาร 2) |
| P0351 | Ignition coil A primary/secondary circuit malfunction | วงจรขดลวดจุดระเบิด A ทำงานผิดพลาด |
| P0352 | Ignition coil B primary/secondary circuit malfunction | วงจรขดลวดจุดระเบิด B ทำงานผิดพลาด |
| P0353 | Ignition coil C primary/secondary circuit malfunction | วงจรขดลวดจุดระเบิด C ทำงานผิดพลาด |
| P0354 | Ignition coil D primary/secondary circuit malfunction | วงจรขดลวดจุดระเบิด D ทำงานผิดพลาด |
| P0355 | Ignition coil E primary/secondary circuit malfunction | วงจรขดลวดจุดระเบิด E ทำงานผิดพลาด |
| P0356 | Ignition coil F primary/secondary circuit malfunction | วงจรขดลวดจุดระเบิด F ทำงานผิดพลาด |
| P0366 | Camshaft position sensor B range/performance (bank 1) | ช่วง/ประสิทธิภาพเซนเซอร์ตำแหน่งเพลาตีน B ผิดปกติ (ธนาคาร 1) |
| P0380 | Glow plug/heater circuit A malfunction | วงจรหัวเทียน/ฮีตเตอร์เผาไหม้ A ทำงานผิดพลาด |
| P0400 | Exhaust gas recirculation flow malfunction | ระบบหมุนเวียนก๊าซไอเสีย (EGR) ไหลผิดปกติ |
| P0401 | Exhaust gas recirculation flow insufficient | ระบบ EGR ไหลไม่เพียงพอ |
| P0402 | Exhaust gas recirculation flow excessive | ระบบ EGR ไหลมากเกินไป |
| P0403 | Exhaust gas recirculation control circuit malfunction | วงจรควบคุมระบบ EGR ทำงานผิดพลาด |
| P0404 | Exhaust gas recirculation control circuit range/performance | ช่วง/ประสิทธิภาพวงจรควบคุมระบบ EGR ผิดปกติ |
| P0405 | EGR sensor A circuit low | สัญญาณเข้าเซนเซอร์ EGR A ต่ำ |
| P0406 | EGR sensor A circuit high | สัญญาณเข้าเซนเซอร์ EGR A สูง |
| P0410 | Secondary air injection system malfunction | ระบบฉีดอากาศเสริมทำงานผิดพลาด |
| P0411 | Secondary air injection system incorrect flow | ระบบฉีดอากาศเสริมไหลไม่ถูกต้อง |
| P0420 | Catalyst system efficiency below threshold (bank 1) | ประสิทธิภาพตัวแปลงไอเสียต่ำกว่าเกณฑ์ (ธนาคาร 1) |
| P0421 | Warm-up catalyst efficiency below threshold (bank 1) | ประสิทธิภาพตัวแปลงไอเสียช่วงวอร์มต่ำกว่าเกณฑ์ (ธนาคาร 1) |
| P0430 | Catalyst system efficiency below threshold (bank 2) | ประสิทธิภาพตัวแปลงไอเสียต่ำกว่าเกณฑ์ (ธนาคาร 2) |
| P0440 | Evaporative emission system malfunction | ระบบระเหยน้ำมันทำงานผิดพลาด |
| P0441 | Evaporative emission system incorrect purge flow | การไหลระเหยกลับ (purge) ไม่ถูกต้อง |
| P0442 | Evaporative emission system small leak detected | ตรวจพบรอยรั่วขนาดเล็กระบบระเหยน้ำมัน |
| P0443 | Evaporative emission purge control valve circuit | วงจรวาล์วควบคุมการระเหยกลับระบบระเหยน้ำมัน |
| P0446 | Evaporative emission vent control circuit | วงจรควบคุมช่องระบายระบบระเหยน้ำมัน |
| P0449 | Evaporative emission vent valve/solenoid circuit | วงจรวาล์ว/โซลอยด์ช่องระบายระบบระเหยน้ำมัน |
| P0451 | Evaporative emission pressure sensor range/performance | ช่วง/ประสิทธิภาพเซนเซอร์แรงดันระบบระเหยน้ำมันผิดปกติ |
| P0452 | Evaporative emission pressure sensor low input | สัญญาณเข้าเซนเซอร์แรงดันระบบระเหยน้ำมันต่ำ |
| P0453 | Evaporative emission pressure sensor high input | สัญญาณเข้าเซนเซอร์แรงดันระบบระเหยน้ำมันสูง |
| P0455 | Evaporative emission system large leak detected | ตรวจพบรอยรั่วขนาดใหญ่ระบบระเหยน้ำมัน |
| P0456 | Evaporative emission system very small leak detected | ตรวจพบรอยรั่วขนาดเล็กมากในระบบระเหยน้ำมัน |
| P0457 | Evaporative emission leak detected (fuel cap loose/off) | ตรวจพบรั่วระบบระเหย (ฝาถังเชื้อเพลิงหลวม/ถอด) |
| P0460 | Fuel level sensor circuit malfunction | วงจรสัญญาณเซนเซอร์ระดับเชื้อเพลิงทำงานผิดพลาด |
| P0461 | Fuel level sensor circuit range/performance | ช่วง/ประสิทธิภาพเซนเซอร์ระดับเชื้อเพลิงผิดปกติ |
| P0462 | Fuel level sensor circuit low input | สัญญาณเข้าเซนเซอร์ระดับเชื้อเพลิงต่ำ |
| P0463 | Fuel level sensor circuit high input | สัญญาณเข้าเซนเซอร์ระดับเชื้อเพลิงสูง |
| P0480 | Cooling fan 1 control circuit malfunction | วงจรควบคุมพัดลมระบายความร้อน 1 ทำงานผิดพลาด |
| P0481 | Cooling fan 2 control circuit malfunction | วงจรควบคุมพัดลมระบายความร้อน 2 ทำงานผิดพลาด |
| P0491 | Secondary air injection system (bank 1) | ระบบฉีดอากาศเสริม (ธนาคาร 1) |
| P0496 | Evaporative emission high purge flow | การระเหยกลับมากเกินไป |
| P0500 | Vehicle speed sensor malfunction | เซนเซอร์ความเร็วรถทำงานผิดพลาด |
| P0501 | Vehicle speed sensor range/performance | ช่วง/ประสิทธิภาพเซนเซอร์ความเร็วรถผิดปกติ |
| P0505 | Idle control system malfunction | ระบบควบคุมรอบเดินเบาทำงานผิดพลาด |
| P0506 | Idle control system RPM lower than expected | รอบเดินเบาต่ำกว่าที่กำหนด |
| P0507 | Idle control system RPM higher than expected | รอบเดินเบาสูงกว่าที่กำหนด |
| P0520 | Engine oil pressure sensor/switch circuit malfunction | วงจรสัญญาณ/สวิตช์แรงดันน้ำมันเครื่องทำงานผิดพลาด |
| P0521 | Engine oil pressure sensor/switch range/performance | ช่วง/ประสิทธิภาพเซนเซอร์แรงดันน้ำมันเครื่องผิดปกติ |
| P0524 | Engine oil pressure too low | แรงดันน้ำมันเครื่องต่ำเกินไป |
| P0530 | A/C refrigerant pressure sensor circuit malfunction | วงจรเซนเซอร์แรงดันสารทำความเย็น A/C ทำงานผิดพลาด |
| P0560 | System voltage malfunction | แรงดันระบบไฟทำงานผิดพลาด |
| P0562 | System voltage low | แรงดันระบบไฟต่ำ |
| P0563 | System voltage high | แรงดันระบบไฟสูง |
| P0571 | Brake switch A circuit malfunction | วงจรสวิตช์เบรก A ทำงานผิดพลาด |
| P0600 | Serial communication link malfunction | วงจรสื่อสารข้อมูลอนุกรมทำงานผิดพลาด |
| P0601 | Control module memory checksum error | หน่วยความจำหน่วยควบคุม checksum ผิดพลาด |
| P0602 | Control module programming error | ข้อผิดพลาดการโปรแกรมหน่วยควบคุม |
| P0603 | Control module keep-alive memory (KAM) error | ข้อผิดพลาดหน่วยความจำ KAM ของหน่วยควบคุม |
| P0604 | Control module RAM error | ข้อผิดพลาด RAM ของหน่วยควบคุม |
| P0605 | Control module ROM error | ข้อผิดพลาด ROM ของหน่วยควบคุม |
| P0606 | Control module processor fault | โปรเซเซอร์หน่วยควบคุมขัดข้อง |
| P0607 | Control module performance | ประสิทธิภาพหน่วยควบคุมผิดปกติ |
| P0620 | Generator control circuit malfunction | วงจรควบคุมไดชาร์จทำงานผิดพลาด |
| P0627 | Fuel pump control circuit open | วงจรเปิดควบคุมปั๊มน้ำมันเชื้อเพลิง |
| P0641 | Sensor reference voltage A circuit open | วงจรแรงดันอ้างอิงเซนเซอร์ A เปิด |
| P0650 | Malfunction indicator lamp (MIL) control circuit | วงจรควบคุมไฟแสดงสถานะความผิดปกติ (MIL) |
| P0700 | Transmission control system malfunction (see transmission codes) | ระบบควบคุมเกียร์ทำงานผิดพลาด (ดูรหัสเกียร์) |
| P0705 | Transmission range sensor circuit malfunction | วงจรสัญญาณเซนเซอร์ตำแหน่งเกียร์ทำงานผิดพลาด |
| P0710 | Transmission fluid temperature sensor circuit | วงจรเซนเซอร์อุณหภูมิน้ำมันเกียร์ |
| P0715 | Input/turbine speed sensor circuit malfunction | วงจรเซนเซอร์ความเร็วขาเข้า/เทอร์ไบน์ทำงานผิดพลาด |
| P0720 | Output speed sensor circuit malfunction | วงจรเซนเซอร์ความเร็วขาออกทำงานผิดพลาด |
| P0725 | Engine speed input circuit malfunction | วงจรสัญญาณความเร็วเครื่องยนต์ทำงานผิดพลาด |
| P0730 | Incorrect gear ratio | อัตราทดเกียร์ไม่ถูกต้อง |
| P0740 | Torque converter clutch circuit malfunction | วงจรคลัตช์แปลงแรงบิดทำงานผิดพลาด |
| P0741 | Torque converter clutch performance or stuck off | คลัตช์แปลงแรงบิดทำงานผิดพลาดหรือค้างปิด |
| P0750 | Shift solenoid A malfunction | โซลอยด์เปลี่ยนเกียร์ A ทำงานผิดพลาด |
| P0755 | Shift solenoid B malfunction | โซลอยด์เปลี่ยนเกียร์ B ทำงานผิดพลาด |
| P0760 | Shift solenoid C malfunction | โซลอยด์เปลี่ยนเกียร์ C ทำงานผิดพลาด |
| P0765 | Shift solenoid D malfunction | โซลอยด์เปลี่ยนเกียร์ D ทำงานผิดพลาด |
| P0770 | Shift solenoid E malfunction | โซลอยด์เปลี่ยนเกียร์ E ทำงานผิดพลาด |
| P0841 | Transmission fluid pressure sensor/switch A range/performance | ช่วง/ประสิทธิภาพเซนเซอร์แรงดันน้ำมันเกียร์ A ผิดปกติ |
| P2002 | Diesel particulate filter efficiency below threshold (bank 1) | ประสิทธิภาพตัวกรองอนุภาคดีเซลต่ำกว่าเกณฑ์ (ธนาคาร 1) |
| P2004 | Intake manifold runner control stuck open (bank 1) | ช่องทางท่อร่วมไอดีค้างเปิด (ธนาคาร 1) |
| P2096 | Post-catalyst fuel trim system too lean (bank 1) | การปรับเชื้อเพลิงหลังตัวแปลงไอเสียบางเกินไป (ธนาคาร 1) |
| P2097 | Post-catalyst fuel trim system too rich (bank 1) | การปรับเชื้อเพลิงหลังตัวแปลงไอเสียข้นเกินไป (ธนาคาร 1) |
| P2101 | Throttle actuator control motor circuit range/performance | ช่วง/ประสิทธิภาพมอเตอร์ตัวขับลิ้นเร่งผิดปกติ |
| P2135 | Throttle/pedal position sensor A/B voltage correlation | ความสัมพันธ์แรงดันเซนเซอร์ตำแหน่งลิ้นเร่ง/แป้นเร่ง A/B |
| P2138 | Throttle/pedal position sensor D/E voltage correlation | ความสัมพันธ์แรงดันเซนเซอร์ตำแหน่งแป้นเร่ง D/E |
| P2177 | System too lean off idle (bank 1) | ส่วนผสมบางเกินไปนอกรอบเดินเบา (ธนาคาร 1) |
| P2187 | System too lean at idle (bank 1) | ส่วนผสมบางเกินไปตอนรอบเดินเบา (ธนาคาร 1) |
| P2188 | System too rich at idle (bank 1) | ส่วนผสมข้นเกินไปตอนรอบเดินเบา (ธนาคาร 1) |
| P2195 | O₂ sensor signal biased/stuck lean (bank 1 sensor 1) | สัญญาณเซนเซอร์ออกซิเจนเบี่ยง/ค้างบาง (ธนาคาร 1 เซนเซอร์ 1) |
| P2196 | O₂ sensor signal biased/stuck rich (bank 1 sensor 1) | สัญญาณเซนเซอร์ออกซิเจนเบี่ยง/ค้างข้น (ธนาคาร 1 เซนเซอร์ 1) |
| P2270 | O₂ sensor signal biased/stuck lean (bank 1 sensor 2) | สัญญาณเซนเซอร์ออกซิเจนเบี่ยง/ค้างบาง (ธนาคาร 1 เซนเซอร์ 2) |
| P2271 | O₂ sensor signal biased/stuck rich (bank 1 sensor 2) | สัญญาณเซนเซอร์ออกซิเจนเบี่ยง/ค้างข้น (ธนาคาร 1 เซนเซอร์ 2) |
| P2279 | Intake air system leak | ระบบอากาศเข้ารั่ว |
| P242F | Diesel particulate filter restriction – ash accumulation | ตัวกรองอนุภาคดีเซลอุดตัน – การสะสมเถ้า |
| P2452 | Diesel particulate filter pressure sensor A circuit | วงจรสัญญาณเซนเซอร์แรงดันตัวกรองอนุภาคดีเซล A |
| P2463 | Diesel particulate filter restriction – soot accumulation | ตัวกรองอนุภาคดีเซลอุดตัน – การสะสมเขม่า |
| U0001 | High-speed CAN communication bus | ระบบสื่อสาร CAN ความเร็วสูง |
| U0073 | Control module communication bus A off | ระบบสื่อสารหน่วยควบคุมบัส A ขาดการเชื่อมต่อ |
| U0100 | Lost communication with engine control module (ECM/PCM) | ขาดการเชื่อมต่อกับหน่วยควบคุมเครื่องยนต์ (ECM/PCM) |
| U0101 | Lost communication with transmission control module (TCM) | ขาดการเชื่อมต่อกับหน่วยควบคุมเกียร์ (TCM) |
| U0121 | Lost communication with anti-lock brake system (ABS) module | ขาดการเชื่อมต่อกับระบบป้องกันล้อล็อก (ABS) |
| U0140 | Lost communication with body control module (BCM) | ขาดการเชื่อมต่อกับหน่วยควบคุมตัวถัง (BCM) |
| U0155 | Lost communication with instrument panel cluster | ขาดการเชื่อมต่อกับแผงมาตรวัด |

Generated sentences (not map entries — code templates):

| Case | English | Thai |
|---|---|---|
| P0301–P0312 | Cylinder N misfire detected | ตรวจพบการติดสะดุดของกระบอกสูบ N |
| P0201–P0212 | Cylinder N injector circuit malfunction | วงจรหัวฉีดกระบอกสูบ N ทำงานผิดพลาด |
| code not in list | No description in the built-in list. Look it up online or in the workshop manual. | ไม่มีคำอธิบายในรายการที่มาพร้อมแอพ กรุณาค้นหาออนไลน์หรือในคู่มือช่าง |

## E. DTC kinds (3 × title/note)

| Kind | English title | Thai title | English note | Thai note |
|---|---|---|---|---|
| STORED | Stored | จัดเก็บแล้ว | Confirmed faults. These usually light the check-engine lamp. | ยืนยันข้อผิดพลาดแล้ว มักจะทำให้ไฟ check engine ติด |
| PENDING | Pending | ยังไม่ยืนยัน | Seen during the current or last drive cycle, not yet confirmed. | พบในรอบการขับขี่ปัจจุบันหรือรอบก่อนหน้า ยังไม่ได้ยืนยัน |
| PERMANENT | Permanent | ถาวร | Clear only after the car re-tests the system and it passes. A scan tool cannot erase them. | ล้างได้เมื่อรถทดสอบระบบผ่านแล้วเท่านั้น เครื่องสแกนล้างไม่ได้ |

## F. Area phrases (`dtcArea`, 16)

| English | Thai |
|---|---|
| Generic | มาตรฐานสากล |
| Manufacturer-specific | เฉพาะผู้ผลิต |
| fuel, air & emission controls | เชื้อเพลิง อากาศ และควบคุมมลพิษ |
| fuel & air metering | การวัดเชื้อเพลิงและอากาศ |
| ignition & misfire | จุดระเบิดและการติดสะดุด |
| auxiliary emission controls | ระบบควบคุมมลพิษเสริม |
| speed, idle & auxiliary inputs | ความเร็ว รอบเดินเบา และสัญญาณเสริม |
| computer & output circuits | คอมพิวเตอร์และวงจรเอาต์พุต |
| transmission | ระบบเกียร์ |
| hybrid propulsion | ระบบขับเคลื่อนไฮบริด |
| powertrain | ระบบส่งกำลัง |
| chassis | ช่วงล่าง |
| body | ตัวถัง |
| network & communication | เครือข่ายและการสื่อสาร |

## Explicitly NOT translated (record of decisions)

- Reading values: `Closed loop`, `λ 1.002`, `Code 4`, `Gear 3 · ratio 0.952`,
  `OBD-II (CARB)`, `Active`/`Inactive`, `Upstream`… — values, not labels.
- Undefined PID rows: `PID NN` (no real name exists).
- CSV export and the share report: every English field as-is.
