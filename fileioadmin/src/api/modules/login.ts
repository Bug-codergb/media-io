import http from "@/api";
import { type Login } from "@/api/interface/index";
import authButtonList from "@/assets/json/authButtonList.json";
import authMenuList from "@/assets/json/authMenuList.json";


export const loginApi = (params: Login.ReqLoginForm) => {
  return http.post("/api/login",params, {})
  };

/**
 * @description 获取菜单列表
 * @returns Promise<Menu.MenuOptions[]>
 */
export const getAuthMenuListApi = () => {
  //return http.get<Menu.MenuOptions[]>( `/menu/list`, {}, { loading: false });
  // 如果想让菜单变为本地数据，注释上一行代码，并引入本地 authMenuList.json 数据
  return authMenuList;
};

/**
 * @description 获取按钮权限
 * @returns Promise<Login.ResAuthButtons>
 */
export const getAuthButtonListApi = () => {
  //return http.get<Login.ResAuthButtons>( `/auth/buttons`, {}, { loading: false });
  // 如果想让按钮权限变为本地数据，注释上一行代码，并引入本地 authButtonList.json 数据
  return authButtonList;
};

/**
 * @description 用户退出登录
 */
export const logoutApi = () => {
  return http.post( `/logout`);
};
