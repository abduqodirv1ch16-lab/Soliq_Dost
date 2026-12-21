/**
 * <h2>Soliq kalendari moduli (E): M4</h2>
 *
 * <p><b>Vazifa.</b> Soliq muddatlari ro'yxatini yuritish va ko'rsatish (ro'yxat va oy ko'rinishi), biznes rejimi bo'yicha filtrlash.
 *
 * <h3>Qismlar</h3>
 * <pre>
 * Foydalanuvchi sahifasi   controller/calendar/CalendarController          (/calendar)
 * Admin sahifalari         controller/calendar/DeadlineAdminController     (/admin/deadlines, faqat ADMIN)
 * Mantiq                   service/calendar/CalendarServiceImpl            (shartnoma: service/calendar/api/CalendarService)
 * Oy jadvali               service/calendar/MonthGrid                      (sof funksiya, bazasiz sinaladi)
 * Baza                     domain/entity/calendar/TaxDeadline, repository/calendar/TaxDeadlineRepository, V400
 * </pre>
 *
 * <h3>Qoidalar</h3>
 * <ul>
 *   <li>Muddat sanalari kodda emas: admin rasmiy manbadan kiritadi.</li>
 *   <li>Barcha "bugun" hisobi Asia/Tashkent zonasida (Clock). Sana LocalDate, jurnal vaqti timestamptz.</li>
 *   <li>businessId berilganda avval {@code BusinessAccessChecker} egalikni tekshiradi (IDOR himoyasi).</li>
 *   <li>Admin amali ({@code create}) audit jurnaliga yoziladi.</li>
 * </ul>
 *
 * <h3>Boshqa modullarga bog'liqlik</h3>
 * C ning {@code BusinessQueryService.getRegime(businessId)} i hali yo'q. Hozir {@code RegimeLookupStub} rejimni bilmaydi,
 * shuning uchun filtr qo'llanmaydi. C interfeysni qo'shganda: {@code RegimeLookup} ning yangi implementatsiyasi yoziladi
 * (u C ning servisini chaqiradi) va stub o'chiriladi.
 */
package uz.pdp.soliqDost.service.calendar;
