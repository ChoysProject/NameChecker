## EAI 명명규칙 검증기 (오프라인 데스크톱)

이 폴더는 **인터넷 없이(JDK만으로)** 실행 가능한 간단한 데스크톱 앱(Swing) 기본 골격입니다.

### 요구사항
- **JDK 17+** (권장)

### 실행 (PowerShell)
프로젝트 루트(`NameChecking`)에서:

```powershell
cd .\java
.\run.ps1
```

### 실행 (CMD)
프로젝트 루트(`NameChecking`)에서:

```bat
cd java
run.bat
```

### 배포용 exe(포터블 폴더) 만들기 (PowerShell)
프로젝트 루트(`NameChecking`)에서:

```powershell
cd .\java
.\package.ps1
```

만약 `.ps1` 실행이 막혀있으면(ExecutionPolicy 오류) 아래처럼 **1회만 우회 실행**하세요:

```powershell
cd .\java
powershell -ExecutionPolicy Bypass -File .\package.ps1
```

결과물:
- `java/dist/NameChecking/NameChecking.exe` (**반드시 `NameChecking/` 폴더 전체**를 복사해서 사용: `rules/` 포함)

### 배포용 exe 만들기 (CMD)

```bat
cd java
package.bat
```

### 규칙 수정
- 규칙 파일: `java/rules/naming-rules.properties`
- 기본은 “인터페이스명(interface)” 1개 규칙이 들어있고, 정규식/길이/금칙어를 바꿔서 바로 적용할 수 있습니다.

### (선택) 규칙 파일 경로를 바꿔서 실행
개발 실행 시:

```powershell
cd .\java
java -cp .\build\classes com.namechecking.App "C:\path\to\rules.properties"
```
