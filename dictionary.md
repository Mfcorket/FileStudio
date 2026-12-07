# FileStudio 文件类型字典

> Phase 0 草案。首期目标：**80+ 格式**，后续随插件扩展逐步覆盖。
> 编辑深度：FULL=完整编辑 · PARTIAL=部分/导出 · VIEW_ONLY=仅查看
>
> 标记 **\[内置\]** 的格式已有专用处理器（见 `com.filestudio.plugin.handlers`）；
> 其余文本类格式由 `TextFileHandler` 兜底解析。
> 语法高亮覆盖 16 种语言（见 `SyntaxLanguageRegistry`），其中部分尚未配专用格式处理器。

## 1. 文本文件（FULL）
| 扩展名 | MIME | 编辑 | 说明 |
|--------|------|------|------|
| txt | text/plain | FULL | 纯文本（内置） |
| log | text/plain | FULL | 日志文件 |
| ini | text/plain | FULL | INI 配置（内置 IniFileHandler） |
| cfg | text/plain | FULL | 通用配置 |
| conf | text/plain | FULL | 配置 |
| properties | application/x-java-properties | FULL | Java 属性文件（内置 PropertiesFileHandler） |
| text | text/plain | FULL | 纯文本 |

## 2. 代码文件（FULL）
| 扩展名 | MIME | 编辑 | 说明 |
|--------|------|------|------|
| java | text/x-java-source | FULL | Java |
| kt, kts | text/x-kotlin | FULL | Kotlin |
| py | text/x-python | FULL | Python |
| js | text/javascript | FULL | JavaScript |
| ts | text/typescript | FULL | TypeScript |
| go | text/x-go | FULL | Go |
| rs | text/rust | FULL | Rust |
| c, h | text/x-c | FULL | C/C++ 头/源 |
| cpp, hpp | text/x-c++src | FULL | C++ |
| cs | text/x-csharp | FULL | C# |
| rb | text/x-ruby | FULL | Ruby |
| php | text/x-php | FULL | PHP |
| swift | text/x-swift | FULL | Swift |
| scala | text/x-scala | FULL | Scala |
| lua | text/x-lua | FULL | Lua |
| sh | application/x-sh | FULL | Shell |
| ps1 | text/x-powershell | FULL | PowerShell |
| sql | application/sql | FULL | SQL |

## 3. 标记类（FULL）
| 扩展名 | MIME | 编辑 | 说明 |
|--------|------|------|------|
| md | text/markdown | FULL | Markdown（内置 MarkdownFileHandler） |
| markdown | text/markdown | FULL | Markdown（内置） |
| rst | text/x-rst | FULL | reStructuredText（内置 RstFileHandler，标题/指令/链接统计） |
| adoc | text/x-asciidoc | FULL | AsciiDoc（内置 AsciiDocFileHandler，标题/块/链接统计） |
| html, htm, xhtml | text/html | FULL | HTML（内置 HtmlFileHandler，标题/深度统计） |
| css | text/css | FULL | CSS（内置 CssFileHandler，规则/属性统计） |
| tex | application/x-tex | FULL | LaTeX（内置 LatexFileHandler，section/宏包/环境统计） |

## 4. 数据交换类（FULL）
| 扩展名 | MIME | 编辑 | 说明 |
|--------|------|------|------|
| json | application/json | FULL | JSON（内置 JsonFileHandler，校验+结构元数据） |
| yaml, yml | application/yaml | FULL | YAML（内置 YamlFileHandler，结构统计） |
| xml | application/xml | FULL | XML（内置 XmlFileHandler，格式校验） |
| toml | application/toml | FULL | TOML（内置 TomlFileHandler，表/键统计） |
| csv | text/csv | FULL | CSV（内置 CsvFileHandler，分隔符/行列统计） |
| tsv | text/tab-separated-values | FULL | TSV（内置 CsvFileHandler） |
| xml plist | application/x-plist | FULL | plist（内置 PlistFileHandler，键/值类型统计；识别二进制 bplist 且拒绝） |

## 5. 压缩归档类（PARTIAL）
| 扩展名 | MIME | 编辑 | 说明 |
|--------|------|------|------|
| zip | application/zip | PARTIAL | ZIP |
| 7z | application/x-7z-compressed | PARTIAL | 7-Zip \[内置\] SevenZipFileHandler 条目名/大小/目录 |
| rar | application/vnd.rar | PARTIAL | [内置] RarFileHandler：RAR4 与 RAR5 条目、压缩方法、加密/固实标记、时间戳 |
| tar | application/x-tar | PARTIAL | tar \[内置\] TarArchiveHandler |
| gz, gzip, tgz | application/gzip | PARTIAL | gzip \[内置\] GzipArchiveHandler |
| rar | application/vnd.rar | PARTIAL | RAR |
| bz2 | application/x-bzip2 | PARTIAL | bzip2 \[内置\] Bzip2FileHandler 块大小/压缩级别/完整性标志 |

## 6. 图片类（PARTIAL）
| 扩展名 | MIME | 编辑 | 说明 |
|--------|------|------|------|
| png | image/png | PARTIAL | PNG |
| jpg, jpeg | image/jpeg | PARTIAL | JPEG |
| gif | image/gif | PARTIAL | GIF |
| webp | image/webp | PARTIAL | WebP |
| bmp | image/bmp | PARTIAL | BMP |
| svg | image/svg+xml | FULL | SVG \[内置\] SvgFileHandler 尺寸/viewBox/标题/图形元素计数，文本可编辑 |
| ico, cur | image/x-icon | VIEW_ONLY | Windows 图标 \[内置\] IcoFileHandler 各尺寸与位深 |
| heic, heif, heix, hevc, heim, heis, hevm, hevs | image/heic | VIEW_ONLY | HEIF/HEIC \[内置\] HeicFileHandler 尺寸/品牌/编码类型 |
| avif, avis | image/avif | VIEW_ONLY | AVIF \[内置\] 同一 ISO-BMFF 容器 |
| tif, tiff | image/tiff | VIEW_ONLY | TIFF \[内置\] TiffFileHandler 尺寸/位深/压缩/DPI |

## 7. 音频类（VIEW_ONLY）
| 扩展名 | MIME | 编辑 | 说明 |
|--------|------|------|------|
| mp3 | audio/mpeg | VIEW_ONLY | MP3 |
| wav | audio/wav | VIEW_ONLY | WAV |
| flac | audio/flac | VIEW_ONLY | FLAC |
| aac | audio/aac | VIEW_ONLY | AAC（ADTS）\[内置\] AudioFileHandler 采样率/声道/比特率/时长 |
| ogg | audio/ogg | VIEW_ONLY | OGG |
| m4a | audio/mp4 | VIEW_ONLY | M4A \[内置\] AudioFileHandler ftyp 品牌/moov 时长/采样率 |

## 8. 视频类（VIEW_ONLY）
| 扩展名 | MIME | 编辑 | 说明 |
|--------|------|------|------|
| mp4 | video/mp4 | VIEW_ONLY | MP4 \[内置\] VideoFileHandler |
| mkv | video/x-matroska | VIEW_ONLY | Matroska \[内置\] 解析 EBML Info/Tracks |
| avi | video/x-msvideo | VIEW_ONLY | AVI \[内置\] VideoFileHandler |
| mov | video/quicktime | VIEW_ONLY | MOV \[内置\] VideoFileHandler |
| webm | video/webm | VIEW_ONLY | WebM \[内置\] 解析 EBML Info/Tracks |
| flv | video/x-flv | VIEW_ONLY | FLV \[内置\] FlvFileHandler 音/视频流标志、首 Tag 类型、onMetaData 时长 |
| wmv | video/x-ms-wmv | VIEW_ONLY | WMV/ASF \[内置\] WmvFileHandler File Properties 时长、流对象 GUID |
| wma | audio/x-ms-wma | VIEW_ONLY | WMA \[内置\] 同一 ASF 处理器 |

## 9. 文档类（PARTIAL）
| 扩展名 | MIME | 编辑 | 说明 |
|--------|------|------|------|
| pdf | application/pdf | PARTIAL | PDF |
| doc / xls / ppt / msi / msg | application/x-ole-storage | PARTIAL | [内置] OleFileHandler：OLE 复合文档，内部流目录、storage 树、文档类型判定 |
| epub | application/epub+zip | PARTIAL | EPUB 电子书 \[内置\] EpubFileHandler 书名/作者/章节数 |
| docx | application/vnd.openxmlformats-officedocument.wordprocessingml.document | PARTIAL | Word \[内置\] OfficeFileHandler 核心/应用属性、段/表格/图片数 |
| xlsx | application/vnd.openxmlformats-officedocument.spreadsheetml.sheet | PARTIAL | Excel \[内置\] 同一处理器，工作表名称与数量 |
| pptx | application/vnd.openxmlformats-officedocument.presentationml.presentation | PARTIAL | PowerPoint \[内置\] 同一处理器，幻灯片数量 |
| odt | application/vnd.oasis.opendocument.text | PARTIAL | OpenDocument 文本 \[内置\] 同一处理器，meta.xml 属性与页数 |

## 10. 数据库类（VIEW_ONLY）
| 扩展名 | MIME | 编辑 | 说明 |
|--------|------|------|------|
| sqlite, sqlite3, db, db3 | application/vnd.sqlite3 | VIEW_ONLY | SQLite \[内置\] SqliteFileHandler（页大小/编码/表数量） |
| parquet | application/vnd.parquet | VIEW_ONLY | Parquet |

## 11. 字体类（VIEW_ONLY）
| 扩展名 | MIME | 编辑 | 说明 |
|--------|------|------|------|
| ttf | font/ttf | VIEW_ONLY | TrueType \[内置\] FontFileHandler |
| otf | font/otf | VIEW_ONLY | OpenType \[内置\] 同一处理器 |
| woff | font/woff | VIEW_ONLY | WOFF \[内置\] 44 字节头、zlib 表解压、name/head/OS-2 |
| woff2 | font/woff2 | VIEW_ONLY | WOFF2 \[内置\] 头部字段 numTables/totalSfntSize（表目录 Brotli 压缩，不展开） |

## 12. 证书/密钥类（VIEW_ONLY）
| 扩展名 | MIME | 编辑 | 说明 |
|--------|------|------|------|
| pem, crt, cer, der | application/x-pem-file | VIEW_ONLY | X.509 证书 \[内置\] CertificateFileHandler |
| p12, pfx | application/x-pkcs12 | VIEW_ONLY | PKCS#12 密钥库 \[内置\] 读取别名/条目/是否含私钥 |
| key | application/x-pem-file | VIEW_ONLY | PEM 私钥 \[内置\] PKCS#8 / PKCS#1，识别 RSA/EC/DSA/Ed25519 |

## 13. 3D 文件（VIEW_ONLY）
| 扩展名 | MIME | 编辑 | 说明 |
|--------|------|------|------|
| obj | model/obj | VIEW_ONLY | Wavefront OBJ \[内置\] 顶点/法线/纹理/面统计、对象与材质名 |
| stl | model/stl | VIEW_ONLY | STL \[内置\] 二进制与 ASCII 双编码、包围盒 |
| gltf, glb | model/gltf+json | VIEW_ONLY | glTF 2.0 \[内置\] JSON 与二进制容器、asset 信息 |
| fbx | model/fbx | VIEW_ONLY | FBX \[内置\] FbxFileHandler 二进制/ASCII 识别、版本与顶层节点数 |

## 14. 游戏资产（VIEW_ONLY）
| 扩展名 | MIME | 编辑 | 说明 |
|--------|------|------|------|
| unity | application/x-unity | FULL | Unity 场景/预置 \[内置\] UnityFileHandler YAML 对象/类 ID 统计，可编辑 |
| prefab | application/x-unity | FULL | \[内置\] 同一处理器（YAML 文本） |
| uasset | application/x-uasset | VIEW_ONLY | UE 资产 \[内置\] UnrealAssetFileHandler 魔数、versioned/unversioned 判定 |
| pak | application/x-pak | VIEW_ONLY | UE 包 \[内置\] PakFileHandler 版本、索引偏移与大小 |

## 15. 移动应用（PARTIAL）
| 扩展名 | MIME | 编辑 | 说明 |
|--------|------|------|------|
| apk / aab / ipa / xapk / apks | application/vnd.android.package-archive | PARTIAL | [内置] ApkFileHandler：包结构、dex、原生库 ABI、v1/v2/v3 签名 |

## 16. 字节码 / 可执行文件（VIEW_ONLY）
| 扩展名 | MIME | 编辑 | 说明 |
|--------|------|------|------|
| class | application/java-vm | VIEW_ONLY | Java 字节码 \[内置\] JavaClassFileHandler（编译版本/类名/修饰符） |
| exe / dll / sys / so / elf / dylib | application/x-msdownload | VIEW_ONLY | [内置] ExecutableFileHandler：PE 与 ELF 头、架构、子系统、入口点、节表、ASLR/DEP、DT_NEEDED |
| parquet | application/vnd.apache.parquet | PARTIAL | [内置] ParquetFileHandler：尾部 FileMetaData、Schema、行数、createdBy、压缩方式（Thrift Compact 解码） |

## 17. 自定义/示例
| 扩展名 | MIME | 编辑 | 说明 |
|--------|------|------|------|
| sample | text/x-sample | FULL | FileStudio 示例插件格式（内置） |

---

### 字段说明
- **编辑深度**：FULL=可读取+修改+回写原格式；PARTIAL=可解析/提取但不能无损回写；VIEW_ONLY=仅展示
- **(内置)**：已有专用 Handler（`com.filestudio.plugin.handlers`）；其余文本类由 `TextFileHandler` 兜底
- `MagicBytesDetector` 已能识别但尚无专用 Handler 的格式：7z、rar、parquet、exe、elf、ole
- 其它格式的专用 Handler 将在 Phase 1/2 通过插件实现

### 格式转换支持
FileStudio 支持以下文本格式互转（通过 `ConversionEngine`）：

| 从 \ 到 | JSON | YAML | TOML | Properties | CSV | INI |
|---------|------|------|------|------------|-----|-----|
| **JSON** | - | ✅ | ✅ | ⚠️ 扁平化 | ⚠️ 仅数组 | ⚠️ 扁平化 |
| **YAML** | ✅ | - | ✅ | ⚠️ 扁平化 | ⚠️ 仅数组 | ⚠️ 扁平化 |
| **TOML** | ✅ | ✅ | - | ⚠️ 扁平化 | ⚠️ 仅数组 | ⚠️ 扁平化 |
| **Properties** | ✅ | ✅ | ✅ | - | ✅ 扁平 | ✅ 分组 |
| **CSV** | ✅ | ✅ | ✅ | ✅ 扁平 | - | ✅ 分组 |
| **INI** | ✅ | ✅ | ✅ | ✅ 扁平 | ✅ 扁平 | - |

**说明**：
- ✅ = 支持转换（可能产生警告）
- ⚠️ = 支持但会产生信息损失警告（如嵌套结构扁平化）
- 不支持图片/音视频/Office/PDF 等二进制格式转换
