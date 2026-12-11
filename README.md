# 파파야톡 (PapayaTalk)

한성대학교 컴퓨터공학부 네트워크프로그래밍 6조 팀 프로젝트입니다.  
별도 외부 라이브러리 없이 순수 Java(`Socket`, `Swing`)로 구현한 실시간 채팅 메신저입니다.

- **상세 프로토콜 명세:** [docs/PROTOCOL.md](docs/PROTOCOL.md)

---

## 구현 현황

- **완료 (프로토콜 1~18번 기반)**
  - 회원가입(`/signup`), 로그인(`/login`), 정상 종료(`/quit`), 공통 응답(`/ok`, `/error`)
  - 회원·친구 관계 파일 저장 및 복구(`data/papaya-users.txt`)
  - 아이디 검색(`/user_search`), 친구 요청·수락·거절·삭제(`/friend_*`)
  - 채팅방 개설(`/create_room`), 참여자 실시간 방 목록 반영(`/room_info`), 재로그인 시 방 복원
  - 채팅창 텍스트 대화 송수신(`/chat` text, `/chat_recv`), 친구 초대(`/invite`), 영구 퇴장(`/leave`) 및 입장·퇴장 안내(`sys`)
- **예정 (이모티콘·이미지 및 프로토콜 19~26번)**
  - 이모티콘(`emoji`)·이미지(`img`) 송수신
  - 메시지 읽음 표시(`/read`, `/read_update`) 및 과거 대화 불러오기(`/history_req`, `/history_res`)
  - 채팅방 금칙어 미니게임(`/game_*`)

---

## 프로젝트 구조 (`src/`)

### `src/server/`
| 파일 | 역할 |
| :--- | :--- |
| `Server.java` | 서버 소켓 시작, 회원·접속자 맵 관리, 데이터 저장/복구 호출 |
| `User.java` | 회원 1명의 정보(아이디, 비밀번호, 닉네임, 친구 목록, 받은 요청) |
| `UserStore.java` | 회원·친구·요청 데이터를 `data/papaya-users.txt`에 저장 및 불러오기 |
| `UserThread.java` | 클라이언트 연결 1개당 스레드, 수신 명령어 파싱 및 기능별 분기 |
| `ChatRoom.java` | 채팅방 1개의 정보(방 번호, 제목, 참여자 목록, 메시지 목록) |
| `ChatMessage.java` | 채팅 메시지 1개의 정보(번호, 유형, 발신자, 시각, 내용, 읽은 사람 목록) |
| `RoomService.java` | 채팅방 만들기, 텍스트 채팅, 초대·퇴장, 로그인 시 방 복원 처리 |

### `src/client/`
| 파일 | 역할 |
| :--- | :--- |
| `Client.java` | 서버 소켓 연결, 송수신 스레드, 서버 응답에 따른 화면 갱신 |
| `LoginFrame.java` | 로그인 화면 |
| `SignupDialog.java` | 회원가입 팝업 창 |
| `MainFrame.java` | 메인 화면 (`친구` / `채팅방` 탭 구성) |
| `UserSearchDialog.java` | 아이디로 친구 검색 및 친구 요청 팝업 창 |
| `RoomItem.java` | 클라이언트 측 채팅방 1개 정보 보관 및 목록 표시 문자열 생성 |
| `CreateRoomDialog.java` | 방 제목 입력 및 친구 다중 선택 채팅방 만들기 팝업 창 |
| `ChatRoomFrame.java` | 채팅방 대화 창 (메시지 표시, 텍스트 전송, 초대·나가기 등) |
| `InviteDialog.java` | 채팅방에 아직 없는 친구를 골라 초대하는 팝업 창 |

---

## 팀 작업 약속

1. **프로토콜 규칙 통일:** [docs/PROTOCOL.md](docs/PROTOCOL.md)를 기준으로 `UTF-8`, 탭(`\t`) 구분, 소문자 명령어·값을 유지합니다.
2. **새 파일 분리 & 공통 파일 최소 수정:** 새 기능은 가능하면 별도 클래스로 만들고, `Server`·`UserThread`·`Client`·`MainFrame` 같은 공통 파일은 필요한 연결 코드만 최소한으로 추가합니다.
4. **스레드 안전:** 클라이언트에서 서버 메시지를 받아 Swing 화면을 바꿀 때는 `SwingUtilities.invokeLater(...)` 안에서 처리합니다.
