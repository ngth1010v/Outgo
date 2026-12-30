export type Lang = 'en' | 'vi'

/**
 * Languages in the switcher, by their own name. To add one: add it to Lang, give it strings below,
 * list it here, and allow its code in index.html's first-paint script.
 */
export const LANGS: { code: Lang; name: string }[] = [
  { code: 'en', name: 'English' },
  { code: 'vi', name: 'Tiếng Việt' },
]

export const GITHUB_URL = 'https://github.com/ngth1010v/Outgo'
export const PLAY_URL = 'https://play.google.com/store/apps/details?id=io.github.ngth1010v.outgo'
export const RELEASES_URL = 'https://github.com/ngth1010v/Outgo/releases/latest'

const en = {
  nav: { home: 'Home', about: 'About', download: 'Download', license: 'License' },
  themeLight: 'Switch to light theme',
  themeDark: 'Switch to dark theme',
  langLabel: 'Language',
  hero: {
    tagline: 'Know where your money goes',
    desc: 'A small, fast expense tracker for Android. It opens on the add screen, works fully offline, and keeps your data on your phone. No account, no ads.',
    version: 'Version',
    android: 'Android 11+',
    github: 'Download beta',
    githubSub: 'APK on GitHub',
    play: 'Google Play',
    playPre: 'Get it on',
    scroll: 'Why Outgo',
  },
  phones: { add: 'Outgo add screen', analysis: 'Outgo analysis screen', home: 'Outgo home screen' },
  about: {
    kicker: 'Why Outgo',
    title: 'Everything a money app should do. Nothing it shouldn’t.',
    lead: 'Most expense trackers want an account, a network connection, or a subscription before they show you your own numbers. Outgo wants none of them.',
    features: [
      {
        icon: 'bolt',
        title: 'Fast to add',
        short: 'Opens on the add screen: type, pick, save.',
        points: [
          'Opens on the add screen: type the amount, pick a category, save.',
          'Empty fields are guessed from your past entries.',
          'Undo is one tap away.',
          'Only want to track spending? Simple mode hides the rest, and you can switch at any time.',
          'Collect several entries as drafts, preview how they hit this month’s budgets and savings, then save them together.',
        ],
      },
      {
        icon: 'lock',
        title: 'Private and fully yours',
        short: 'No internet, no account, no ads. One backup file.',
        points: [
          'No internet permission needed.',
          'No fees, no ads, no analytics, no bank login.',
          'Your whole history, icons included, backs up to a single file you keep wherever you like.',
          'Open source under the MIT license.',
        ],
      },
      {
        icon: 'chart',
        title: '100+ charts, smart budgets',
        short: 'Every chart free, and budgets that look ahead.',
        points: [
          'Build your own pages from 20 daily, 48 monthly and 52 yearly charts: cash flow, day calendar, budget forecasts, savings pace.',
          'Budgets show what is left and what you can still spend per day.',
          'See whether you are ahead of or behind plan.',
          'Nothing to pay for.',
        ],
      },
    ],
    more: 'Show more',
    less: 'Show less',
    compareTitle: 'Outgo vs. a typical expense app',
    compareCols: ['', 'Outgo', 'Typical app'],
    compareRows: [
      ['Sign-up', 'Not needed', 'Account usually required'],
      ['Ads & tracking', 'None', 'Common in free tiers'],
      ['Internet access', 'Not requested', 'Needed for sync and login'],
      ['Advanced charts', 'All 100+ included', 'Often a subscription'],
      ['Your data', 'One backup file you own', 'Stored on their servers'],
      ['Source code', 'Open (MIT)', 'Closed'],
    ],
  },
  download: {
    kicker: 'Download',
    title: 'Start tracking in a minute',
    text: 'Outgo is now on Google Play. Want new versions earlier? Install the beta APK from GitHub; both can live on your phone side by side.',
    notes: [
      'Requires Android 11 or newer.',
      'New beta versions install over the old one and keep your data.',
      'Free, with no in-app purchases.',
    ],
    appName: 'Outgo: Expense Tracker',
    phoneTitle: 'Reviews',
    phoneReview: 'Using Outgo? Leave a review on Google Play.',
    phoneBadge: 'Now on Google Play',
  },
  footer: { made: 'Made by ngth1010v', source: 'Source code', privacy: 'Privacy policy' },
  legal: {
    title: 'License & Privacy',
    lead: 'Outgo is free, open-source software. Here is the license for its code and how the app handles your data.',
    licenseTitle: 'Software license (MIT)',
    privacyTitle: 'Privacy policy',
    back: 'Back to home',
  },
}

export type Strings = typeof en

const vi: Strings = {
  nav: { home: 'Trang chủ', about: 'Giới thiệu', download: 'Tải về', license: 'Giấy phép' },
  themeLight: 'Chuyển sang giao diện sáng',
  themeDark: 'Chuyển sang giao diện tối',
  langLabel: 'Ngôn ngữ',
  hero: {
    tagline: 'Biết tiền của bạn đi đâu',
    desc: 'Ứng dụng quản lý chi tiêu nhỏ gọn, nhanh cho Android. Mở ra là ghi ngay, dùng hoàn toàn ngoại tuyến, dữ liệu nằm trên máy bạn. Không cần tài khoản, không quảng cáo.',
    version: 'Phiên bản',
    android: 'Android 11+',
    github: 'Tải bản beta',
    githubSub: 'APK trên GitHub',
    play: 'Google Play',
    playPre: 'Tải trên',
    scroll: 'Vì sao chọn Outgo',
  },
  phones: { add: 'Màn hình ghi giao dịch', analysis: 'Màn hình phân tích', home: 'Màn hình tổng quan' },
  about: {
    kicker: 'Vì sao chọn Outgo',
    title: 'Làm đủ những gì một app tài chính cần. Không làm điều nó không nên.',
    lead: 'Phần lớn ứng dụng chi tiêu đòi tài khoản, kết nối mạng hoặc gói trả phí trước khi cho bạn xem chính số liệu của mình. Outgo không đòi gì cả.',
    features: [
      {
        icon: 'bolt',
        title: 'Ghi nhanh',
        short: 'Mở ra là ghi ngay: nhập, chọn, lưu.',
        points: [
          'Mở ra là màn hình ghi: nhập số tiền, chọn danh mục, lưu.',
          'Các ô còn trống được đoán từ giao dịch cũ.',
          'Hoàn tác chỉ cần một chạm.',
          'Chỉ muốn theo dõi chi tiêu? Chế độ đơn giản ẩn bớt phần còn lại, đổi lại bất cứ lúc nào.',
          'Gom nhiều khoản thành bản nháp, xem trước ảnh hưởng đến ngân sách và tiết kiệm của tháng, rồi lưu cùng lúc.',
        ],
      },
      {
        icon: 'lock',
        title: 'Riêng tư, hoàn toàn của bạn',
        short: 'Không internet, không tài khoản, không quảng cáo.',
        points: [
          'Không cần quyền truy cập internet.',
          'Không trả phí, không quảng cáo, không theo dõi, không đăng nhập ngân hàng.',
          'Toàn bộ lịch sử, kể cả icon, sao lưu vào một file duy nhất mà bạn tự chọn nơi giữ.',
          'Mã nguồn mở theo giấy phép MIT.',
        ],
      },
      {
        icon: 'chart',
        title: '100+ biểu đồ, ngân sách thông minh',
        short: 'Biểu đồ miễn phí hết, ngân sách nhìn trước.',
        points: [
          'Tự tạo trang thống kê từ 20 biểu đồ ngày, 48 biểu đồ tháng và 52 biểu đồ năm: dòng tiền, lịch theo ngày, dự báo ngân sách, tiến độ tiết kiệm.',
          'Ngân sách cho biết còn lại bao nhiêu, mỗi ngày còn được chi bao nhiêu.',
          'Biết bạn đang nhanh hay chậm hơn kế hoạch.',
          'Không có gì cần trả phí.',
        ],
      },
    ],
    more: 'Xem thêm',
    less: 'Thu gọn',
    compareTitle: 'Outgo so với một app chi tiêu thông thường',
    compareCols: ['', 'Outgo', 'App thông thường'],
    compareRows: [
      ['Đăng ký', 'Không cần', 'Thường bắt buộc có tài khoản'],
      ['Quảng cáo & theo dõi', 'Không có', 'Phổ biến ở bản miễn phí'],
      ['Truy cập internet', 'Không yêu cầu', 'Cần để đồng bộ, đăng nhập'],
      ['Biểu đồ nâng cao', 'Đủ cả 100+', 'Thường phải trả phí'],
      ['Dữ liệu của bạn', 'Một file sao lưu bạn giữ', 'Lưu trên máy chủ của họ'],
      ['Mã nguồn', 'Mở (MIT)', 'Đóng'],
    ],
  },
  download: {
    kicker: 'Tải về',
    title: 'Bắt đầu ghi chép trong một phút',
    text: 'Outgo đã có trên Google Play. Muốn dùng phiên bản mới sớm hơn? Cài bản beta (APK) từ GitHub; hai bản có thể cài song song trên cùng một máy.',
    notes: [
      'Cần Android 11 trở lên.',
      'Bản beta mới cài đè lên bản cũ và giữ nguyên dữ liệu.',
      'Miễn phí, không có mua hàng trong ứng dụng.',
    ],
    appName: 'Outgo: Quản lý chi tiêu',
    phoneTitle: 'Đánh giá',
    phoneReview: 'Bạn đang dùng Outgo? Hãy để lại đánh giá trên Google Play.',
    phoneBadge: 'Đã có trên Google Play',
  },
  footer: { made: 'Phát triển bởi ngth1010v', source: 'Mã nguồn', privacy: 'Chính sách quyền riêng tư' },
  legal: {
    title: 'Giấy phép & Quyền riêng tư',
    lead: 'Outgo là phần mềm miễn phí, mã nguồn mở. Dưới đây là giấy phép của mã nguồn và cách ứng dụng xử lý dữ liệu của bạn.',
    licenseTitle: 'Giấy phép phần mềm (MIT)',
    privacyTitle: 'Chính sách quyền riêng tư',
    back: 'Về trang chủ',
  },
}

export const strings: Record<Lang, Strings> = { en, vi }
