// 请求响应参数（不包含data）
export interface Result {
  code: number;
  msg: string;
}

// 请求响应参数（包含data）
export interface ResultData<T = any> extends Result {
  data: T;
}

// 分页响应参数
export interface ResPage<T> {
  list: T[];
  pageNum: number;
  pageSize: number;
  total: number;
}

// 分页请求参数
export interface ReqPage {
  pageNum: number;
  pageSize: number;
}

// 文件上传模块
export namespace Upload {
  export interface ResFileUrl {
    fileUrl: string;
  }

  // 大文件上传初始化参数
  export interface ReqUploadInit {
    bucket: string;
    fileName: string;
    fileMd5: string;
    fileSize: number;
    chunkSize: number;
  }

  // 大文件上传初始化响应
  export interface ResUploadInit {
    /** 已上传的分片序号数组（断点续传） */
    uploadedChunks: number[];
    /** 是否已上传过（秒传） */
    finished: boolean;
    /** 总分片数 */
    totalChunks: number;
  }

  // 获取分片预签名 URL 参数
  export interface ReqChunkUrl {
    bucket: string;
    fileMd5: string;
    chunkNumber: number;
  }

  // 分片预签名 URL 响应
  export interface ResChunkUrl {
    uploadUrl: string;
  }

  // 合并分片参数
  export interface ReqMergeChunk {
    bucket: string;
    fileMd5: string;
    fileName: string;
    totalChunks: number;
  }

  // 小文件上传预签名 URL 参数
  export interface ReqMiniFileUrl {
    bucket: string;
    fileName: string;
    fileMd5: string;
  }
}

// 登录模块
export namespace Login {
  export interface ReqLoginForm {
    username: string;
    password: string;
  }
  export interface ResLogin {
    access_token: string;
  }
  export interface ResAuthButtons {
    [key: string]: string[];
  }
}

// 用户管理模块
export namespace User {
  export interface ReqUserParams extends ReqPage {
    username: string;
    gender: number;
    idCard: string;
    email: string;
    address: string;
    createTime: string[];
    status: number;
  }
  export interface ResUserList {
    id: string;
    username: string;
    gender: number;
    user: { detail: { age: number } };
    idCard: string;
    email: string;
    address: string;
    createTime: string;
    status: number;
    avatar: string;
    photo: any[];
    children?: ResUserList[];
  }
  export interface ResStatus {
    userLabel: string;
    userValue: number;
  }
  export interface ResGender {
    genderLabel: string;
    genderValue: number;
  }
  export interface ResDepartment {
    id: string;
    name: string;
    children?: ResDepartment[];
  }
  export interface ResRole {
    id: string;
    name: string;
    children?: ResDepartment[];
  }
}
