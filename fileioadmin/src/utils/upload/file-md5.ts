import SparkMD5 from "spark-md5";

/**
 * 分片读取文件并增量计算 MD5（避免一次性读入大文件撑爆内存）
 * @param file 目标文件
 * @param onProgress hash 计算进度回调（0-100）
 */
export function calcFileMD5(file: File, onProgress?: (percent: number) => void): Promise<string> {
  return new Promise((resolve, reject) => {
    const spark = new SparkMD5.ArrayBuffer();
    const reader = new FileReader();
    const readChunkSize = 2 * 1024 * 1024; // 每次读取 2MB
    const chunks = Math.max(1, Math.ceil(file.size / readChunkSize));
    let currentChunk = 0;

    reader.onload = e => {
      spark.append(e.target!.result as ArrayBuffer);
      currentChunk++;
      onProgress?.(Math.round((currentChunk / chunks) * 100));
      if (currentChunk < chunks) {
        loadNext();
      } else {
        resolve(spark.end());
      }
    };
    reader.onerror = () => reject(reader.error ?? new Error("读取文件失败"));

    function loadNext() {
      const start = currentChunk * readChunkSize;
      const end = Math.min(start + readChunkSize, file.size);
      reader.readAsArrayBuffer(file.slice(start, end));
    }

    loadNext();
  });
}
