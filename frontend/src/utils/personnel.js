import { Camera, MagicStick } from '@element-plus/icons-vue'
import {
  createMakeupArtist,
  createPhotographer,
  deleteMakeupArtist,
  deletePhotographer,
  getAdminMakeupArtistList,
  getAdminPhotographerList,
  getMakeupArtistDetail,
  getMakeupArtistList,
  getPhotographerDetail,
  getPhotographerList,
  updateMakeupArtist,
  updatePhotographer
} from '@/api'

const PERSONNEL_CONFIGS = {
  PHOTOGRAPHER: {
    resourceType: 'PHOTOGRAPHER',
    label: '摄影师',
    routePath: '/photographers',
    icon: Camera,
    getList: getPhotographerList,
    getDetail: getPhotographerDetail,
    getAdminList: getAdminPhotographerList,
    create: createPhotographer,
    update: updatePhotographer,
    remove: deletePhotographer
  },
  MAKEUP_ARTIST: {
    resourceType: 'MAKEUP_ARTIST',
    label: '化妆师',
    routePath: '/makeup-artists',
    icon: MagicStick,
    getList: getMakeupArtistList,
    getDetail: getMakeupArtistDetail,
    getAdminList: getAdminMakeupArtistList,
    create: createMakeupArtist,
    update: updateMakeupArtist,
    remove: deleteMakeupArtist
  }
}

export function getPersonnelConfig(resourceType) {
  return PERSONNEL_CONFIGS[resourceType] || PERSONNEL_CONFIGS.PHOTOGRAPHER
}
