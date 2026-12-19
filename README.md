# 파파야톡 (PapayaTalk)

한성대학교 컴퓨터공학부 네트워크프로그래밍 6조 팀 프로젝트입니다.  
별도 외부 라이브러리 없이 Java `Socket`과 Swing을 사용해 구현한 실시간 채팅 메신저입니다.

- **상세 프로토콜 명세:** [docs/PROTOCOL.md](docs/PROTOCOL.md)

---

## 구현 현황

### 완료

**회원 및 친구 관리**
- 회원가입 및 로그인 (`/signup`, `/login`)
- 회원 정보 및 친구 관계 저장·복구
- 아이디 검색 및 친구 요청·수락·거절·삭제 (`/user_search`, `/friend_*`)

**채팅방 및 메시지**
- 친구를 선택해 채팅방 생성 (`/create_room`)
- 참여자에게 채팅방 정보 실시간 반영 (`/room_info`)
- 로그인 후 기존 채팅방 목록 복원
- 텍스트·이모티콘(8종)·이미지(Base64) 메시지 송수신 (`/chat`, `/chat_recv`)
- 전송된 이미지 클릭 시 확대 보기 팝업
- 친구 초대 (`/invite`), 채팅방 영구 퇴장 (`/leave`)
- 입장·퇴장 시스템 메시지 (`sys`)
- 메시지 실시간 읽음 표시 (`/read`, `/read_update`)
- 채팅창을 열 때 이전 대화 불러오기 (`/history_req`, `/history_res`)
- 채팅방·채팅 내역 저장·복구

**금칙어 미니게임**
- 채팅방에서 게임 제한 시간 설정 및 시작 (`/game_start`)
- 참여자별 금칙어 제출 (`/game_word`)
- 게임 준비·시작 및 금칙어 사용 경고 알림 (`/game_event`)
- 게임 종료 후 벌점 순위 및 결과 표시 (`/game_result`)
- 게임 중 퇴장·접속 종료 참여자 처리

> 총 26개 응용 계층 프로토콜 전체 구현이 완료되었습니다. (기본 이모티콘 아이콘 리소스: Twemoji, CC-BY 4.0)

---

## 프로젝트 구조 (`src/`)

### `src/server/`

| 파일 | 역할 |
| :--- | :--- |
| `Server.java` | 서버 소켓 시작, 회원·접속자 관리, 데이터 저장·복구 및 `MiniGameService` 생성 |
| `User.java` | 회원 1명의 정보(아이디, 비밀번호, 닉네임, 친구 목록, 받은 요청) |
| `UserStore.java` | 회원·친구·요청 데이터를 `data/papaya-users.txt`에 저장하고 불러오기 |
| `RoomStore.java` | 채팅방·채팅 내역·읽은 사람 목록을 `data/papaya-rooms.txt`에 저장하고 불러오기 |
| `UserThread.java` | 클라이언트 연결별 스레드, 수신 명령어 파싱 및 기능별 요청 분기 |
| `ChatRoom.java` | 채팅방 정보(방 번호, 제목, 참여자 목록, 메시지 목록) |
| `ChatMessage.java` | 메시지 정보(번호, 유형, 발신자, 시각, 내용, 읽은 사람 목록) |
| `RoomService.java` | 채팅방 생성·정보 전달, 텍스트·이모티콘·이미지 채팅, 읽음 처리, 과거 기록 전송, 친구 초대·퇴장 및 금칙어 검사 연결 |
| `MiniGame.java` | 채팅방별 게임 제한 시간, 참여자, 금칙어, 벌점 및 타이머 상태 보관 |
| `MiniGameService.java` | 금칙어 게임 시작·진행·판정·벌점 집계·결과 전송 처리 |

### `src/client/`

| 파일 | 역할 |
| :--- | :--- |
| `Client.java` | 서버 소켓 연결, 송수신 스레드 및 서버 응답에 따른 화면 갱신 |
| `LoginFrame.java` | 로그인 화면 |
| `SignupDialog.java` | 회원가입 팝업 창 |
| `MainFrame.java` | 메인 화면(친구 / 채팅방 탭 구성) |
| `UserSearchDialog.java` | 아이디로 친구 검색 및 친구 요청 팝업 창 |
| `RoomItem.java` | 클라이언트 측 채팅방 정보 보관 및 목록 표시 문자열 생성 |
| `CreateRoomDialog.java` | 방 제목 입력 및 친구 다중 선택 채팅방 생성 팝업 창 |
| `ChatRoomFrame.java` | 채팅방 대화 창, 텍스트·이모티콘·이미지 표시·전송, 초대·나가기 및 미니게임 UI |
| `MediaUtil.java` | Twemoji 이모티콘 리소스 로드 및 채팅용 이미지 축소·Base64 인코딩/디코딩 |
| `EmojiDialog.java` | 채팅방에서 보낼 기본 이모티콘 8종 선택 팝업 창 |
| `emojis/` | 기본 이모티콘 PNG 리소스 8종 (Twemoji, CC-BY 4.0) |
| `InviteDialog.java` | 채팅방에 아직 없는 친구를 골라 초대하는 팝업 창 |
| `MiniGameController.java` | 게임 이벤트 및 결과 처리, 금칙어 입력창과 게임 안내 팝업 관리 |

---



## 팀 작업 약속

1. **프로토콜 규칙 통일:** [docs/PROTOCOL.md](docs/PROTOCOL.md)를 기준으로 UTF-8 인코딩, 한 줄 한 메시지, 탭(`\t`) 구분을 유지합니다.
2. **새 파일 분리 및 공통 파일 최소 수정:** 새 기능은 가능하면 별도 클래스로 구현하고, `Server`, `UserThread`, `Client`, `RoomService` 등 공통 파일은 필요한 연결 코드만 추가합니다.
3. **스레드 안전:** 서버 메시지를 수신한 뒤 Swing 화면을 변경할 때는 `SwingUtilities.invokeLater(...)`를 사용해 이벤트 디스패치 스레드(EDT)에서 처리합니다.
