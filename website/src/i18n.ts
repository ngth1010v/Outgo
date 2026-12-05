export type Lang = 'en' | 'vi'

export const GITHUB_URL = 'https://github.com/ngth1010v/Outgo'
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
    playSub: 'Coming soon',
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
        title: 'Opens straight to “Add”',
        text: 'No dashboard to tap through. Type the amount, pick a category, save. Outgo guesses the empty fields from your past entries, and Undo is one tap away.',
      },
      {
        icon: 'lock',
        title: 'Private by design',
        text: 'The app has no internet permission at all. No sign-up, no ads, no analytics, no bank login. Your records never leave your phone.',
      },
      {
        icon: 'chart',
        title: '94 charts, all free',
        text: 'Build your own pages from 45 monthly and 49 yearly charts: cash flow, day calendar, budget forecasts, savings pace. Nothing is locked behind a premium tier.',
      },
      {
        icon: 'target',
        title: 'Budgets that look ahead',
        text: 'See what is left, what you can still spend per day, and whether you are ahead of or behind plan. Savings targets and your free balance sit right on Home.',
      },
      {
        icon: 'layers',
        title: 'Drafts before you commit',
        text: 'Collect several transactions, preview how they hit this month’s budgets and savings, then save them together.',
      },
      {
        icon: 'file',
        title: 'One file, fully yours',
        text: 'Your whole history, icons included, backs up to a single file you keep wherever you like. The app is open source under the MIT license.',
      },
    ],
    compareTitle: 'Outgo vs. a typical expense app',
    compareCols: ['', 'Outgo', 'Typical app'],
    compareRows: [
      ['Sign-up', 'Not needed', 'Account usually required'],
      ['Ads & tracking', 'None', 'Common in free tiers'],
      ['Internet access', 'Not requested', 'Needed for sync and login'],
      ['Advanced charts', 'All 94 included', 'Often a subscription'],
      ['Your data', 'One backup file you own', 'Stored on their servers'],
      ['Source code', 'Open (MIT)', 'Closed'],
    ],
  },
  download: {
    kicker: 'Download',
    title: 'Start tracking in a minute',
    text: 'Install the beta APK from GitHub today. The Google Play version is on its way; both can live on your phone side by side.',
    notes: [
      'Requires Android 11 or newer.',
      'New beta versions install over the old one and keep your data.',
      'Free, with no in-app purchases.',
    ],
    phoneTitle: 'Reviews',
    phoneSoon: 'Google Play reviews will appear here once Outgo is published.',
    phoneBadge: 'Coming soon to Google Play',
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
    playSub: 'Sắp ra mắt',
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
        title: 'Mở ra là ghi ngay',
        text: 'Không phải bấm qua màn hình tổng quan. Nhập số tiền, chọn danh mục, lưu. Outgo đoán các ô còn trống từ giao dịch cũ, và hoàn tác chỉ cần một chạm.',
      },
      {
        icon: 'lock',
        title: 'Riêng tư ngay từ đầu',
        text: 'Ứng dụng không có quyền truy cập internet. Không đăng ký, không quảng cáo, không theo dõi, không đăng nhập ngân hàng. Dữ liệu không bao giờ rời điện thoại.',
      },
      {
        icon: 'chart',
        title: '94 biểu đồ, miễn phí hết',
        text: 'Tự tạo trang thống kê từ 45 biểu đồ tháng và 49 biểu đồ năm: dòng tiền, lịch theo ngày, dự báo ngân sách, tiến độ tiết kiệm. Không có gì bị khóa sau gói trả phí.',
      },
      {
        icon: 'target',
        title: 'Ngân sách nhìn trước',
        text: 'Biết còn lại bao nhiêu, mỗi ngày còn được chi bao nhiêu, và bạn đang nhanh hay chậm hơn kế hoạch. Mục tiêu tiết kiệm và tiền tự do hiện ngay ở Tổng quan.',
      },
      {
        icon: 'layers',
        title: 'Bản nháp trước khi lưu',
        text: 'Gom nhiều giao dịch, xem trước ảnh hưởng đến ngân sách và tiết kiệm của tháng, rồi lưu cùng lúc.',
      },
      {
        icon: 'file',
        title: 'Một file, hoàn toàn của bạn',
        text: 'Toàn bộ lịch sử, kể cả icon, được sao lưu vào một file duy nhất mà bạn tự chọn nơi giữ. Mã nguồn mở theo giấy phép MIT.',
      },
    ],
    compareTitle: 'Outgo so với một app chi tiêu thông thường',
    compareCols: ['', 'Outgo', 'App thông thường'],
    compareRows: [
      ['Đăng ký', 'Không cần', 'Thường bắt buộc có tài khoản'],
      ['Quảng cáo & theo dõi', 'Không có', 'Phổ biến ở bản miễn phí'],
      ['Truy cập internet', 'Không yêu cầu', 'Cần để đồng bộ, đăng nhập'],
      ['Biểu đồ nâng cao', 'Đủ cả 94', 'Thường phải trả phí'],
      ['Dữ liệu của bạn', 'Một file sao lưu bạn giữ', 'Lưu trên máy chủ của họ'],
      ['Mã nguồn', 'Mở (MIT)', 'Đóng'],
    ],
  },
  download: {
    kicker: 'Tải về',
    title: 'Bắt đầu ghi chép trong một phút',
    text: 'Cài bản beta (APK) từ GitHub ngay hôm nay. Bản Google Play đang được chuẩn bị; hai bản có thể cài song song trên cùng một máy.',
    notes: [
      'Cần Android 11 trở lên.',
      'Bản beta mới cài đè lên bản cũ và giữ nguyên dữ liệu.',
      'Miễn phí, không có mua hàng trong ứng dụng.',
    ],
    phoneTitle: 'Đánh giá',
    phoneSoon: 'Đánh giá trên Google Play sẽ hiện ở đây khi Outgo được phát hành.',
    phoneBadge: 'Sắp có trên Google Play',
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
